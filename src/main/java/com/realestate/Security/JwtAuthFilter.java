package com.realestate.Security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.realestate.Services.LoginService;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationContext;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;


@Slf4j
@Component
@RequiredArgsConstructor
public class JwtAuthFilter extends OncePerRequestFilter {

    private final JwtUtil jwtUtil;
    private final ApplicationContext applicationContext;  // bring this back

    private static final ObjectMapper MAPPER = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

    private static final Set<String> PUBLIC_PATHS = Set.of(
            "/api/auth/login",
            "/api/auth/logout",
            "/api/auth/register/admin",
            "/api/auth/register/agency",
            "/api/auth/verify",
            "/api/auth/verify/resend"
    );

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {

        if (PUBLIC_PATHS.contains(request.getRequestURI())) {
            filterChain.doFilter(request, response);
            return;
        }


        String token = extractToken(request);

        if (token != null) {

            try {
                jwtUtil.extractClaims(token); // throws ExpiredJwtException if expired
            } catch (ExpiredJwtException ex) {
                log.debug("Expired JWT for {}: {}", request.getRequestURI(), ex.getMessage());
                sendErrorResponse(response, HttpServletResponse.SC_UNAUTHORIZED,
                        "TOKEN_EXPIRED", "Your session has expired. Please log in again.");
                return;
            } catch (JwtException | IllegalArgumentException ex) {
                log.debug("Malformed JWT for {}: {}", request.getRequestURI(), ex.getMessage());
                sendErrorResponse(response, HttpServletResponse.SC_UNAUTHORIZED,
                        "TOKEN_INVALID", "Your session is invalid. Please log in again.");
                return;
            }
            if (jwtUtil.isTokenValid(token)) {
                if (jwtUtil.isSetupToken(token)) {
                    filterChain.doFilter(request, response);
                    return;
                }


                LoginService loginService = applicationContext.getBean(LoginService.class);
                if (loginService.isTokenBlacklisted(token)) {
                    sendErrorResponse(response, HttpServletResponse.SC_UNAUTHORIZED,
                            "TOKEN_INVALIDATED", "This session has been logged out. Please log in again.");
                    return;
                }

                String email  = jwtUtil.extractEmail(token);
                String role   = jwtUtil.extractRole(token);
                Long agencyId = jwtUtil.extractAgencyId(token);
                Long userId   = jwtUtil.extractUserId(token);
                if (!loginService.isSessionValid(userId)) {
                    sendErrorResponse(response, HttpServletResponse.SC_UNAUTHORIZED,
                            "USER_NOT_FOUND", "This account no longer exists.");
                    return;
                }

                AgentPrincipal principal = new AgentPrincipal(email, agencyId, userId, role);
                UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                        principal, null, List.of(new SimpleGrantedAuthority(role))
                );
                SecurityContextHolder.getContext().setAuthentication(auth);
            }
        }

        filterChain.doFilter(request, response);
    }

    private void sendErrorResponse(HttpServletResponse response,
                                   int status,
                                   String errorCode,
                                   String message) throws IOException {
        response.setStatus(status);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");

        Map<String, Object> body = Map.of(
                "timestamp", LocalDateTime.now().toString(),
                "status",    status,
                "error",     errorCode,
                "message",   message
        );
        response.getWriter().write(MAPPER.writeValueAsString(body));
    }

    private String extractToken(HttpServletRequest request) {
        if (request.getCookies() != null) {
            for (jakarta.servlet.http.Cookie cookie : request.getCookies()) {
                if ("im_auth_token".equals(cookie.getName())) {
                    return cookie.getValue();
                }
            }
        }
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            return header.substring(7);
        }
        return null;
    }
}

