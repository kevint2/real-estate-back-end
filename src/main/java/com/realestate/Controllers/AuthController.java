package com.realestate.Controllers;

import com.realestate.DataObjects.Auth.ChangePasswordRequest;
import org.springframework.security.core.context.SecurityContextHolder;
import com.realestate.DataObjects.Auth.*;
import com.realestate.Exceptions.AuthException;
import com.realestate.Models.User;
import com.realestate.Repositories.UserRepository;
import com.realestate.Security.AgentPrincipal;
import com.realestate.Services.AuthService;
import com.realestate.Services.LoginService;
import com.realestate.Services.TwoFaService;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.beans.factory.annotation.Value;
import com.realestate.Services.PasswordResetService;

import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private static final String TWO_FA_PENDING_COOKIE = "2fa_pending_user_id";
    private static final String AUTH_TOKEN_COOKIE = "im_auth_token";
    private final AuthService authService;
    private final LoginService loginService;
    private final TwoFaService twoFaService;
    private final UserRepository userRepository;
    private final PasswordResetService passwordResetService;
    @Value("${app.cookie.secure:false}")
    private boolean cookieSecure;

    @PostMapping("/register/admin")
    public ResponseEntity<SetupTokenResponse> registerAdmin(@Valid @RequestBody RegisterAdminRequest request) {
        try {
            return ResponseEntity.status(201).body(authService.registerAdmin(request));
        } catch (Exception e) {
            log.error("Error in registerAdmin: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @PostMapping("/register/agency")
    public ResponseEntity<Map<String, String>> registerAgency(@Valid @RequestBody RegisterAgencyRequest request) {
        try {
            Map<String, String> info = authService.registerAgency(request);
            return ResponseEntity.ok(Map.of(
                    "status", "VERIFICATION_PENDING",
                    "email", info.get("email"),
                    "username", info.get("username"),
                    "message", "Agency registered successfully. A verification email has been sent to " + info.get("email") + "."
            ));
        } catch (Exception e) {
            log.error("Error in registerAgency: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest req, HttpServletResponse response) {
        try {
            AuthResponse result = loginService.login(req);

            if (result.isRequires2FA()) {
                Cookie cookie = new Cookie(TWO_FA_PENDING_COOKIE, String.valueOf(result.getUserId()));
                cookie.setHttpOnly(true);
                cookie.setSecure(cookieSecure);
                cookie.setPath("/api/auth");
                cookie.setMaxAge(300);
                response.addCookie(cookie);
            } else {
                Cookie authCookie = new Cookie(AUTH_TOKEN_COOKIE, result.getToken());
                authCookie.setHttpOnly(true);
                authCookie.setSecure(cookieSecure);
                authCookie.setPath("/");
                authCookie.setMaxAge(86400);
                response.addCookie(authCookie);
                clearPendingCookie(response);
            }

            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.error("Error in login for user={}: {}", req.getUsername(), e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(HttpServletRequest request, HttpServletResponse response) {
        try {
            String token = extractTokenFromRequest(request);
            if (token != null) {
                try {
                    loginService.logout(token);
                } catch (Exception ignored) {
                }
            }

            Cookie authCookie = new Cookie(AUTH_TOKEN_COOKIE, "");
            authCookie.setHttpOnly(true);
            authCookie.setSecure(cookieSecure);
            authCookie.setPath("/");
            authCookie.setMaxAge(0);
            response.addCookie(authCookie);
            clearPendingCookie(response);
            return ResponseEntity.ok().build();
        } catch (Exception e) {
            log.error("Error in logout: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @PostMapping("/verify")
    public ResponseEntity<Void> verifyEmail(@RequestParam String token) {
        try {
            authService.verifyEmail(token);
            return ResponseEntity.ok().build();
        } catch (Exception e) {
            log.error("Error in verifyEmail: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @PostMapping("/verify/resend")
    public ResponseEntity<Void> resendVerification(@RequestParam String username) {
        try {
            authService.resendVerification(username);
            return ResponseEntity.ok().build();
        } catch (Exception e) {
            log.error("Error in resendVerification for username={}: {}", username, e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @PostMapping("/2fa/enable")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Enable2FAResponse> enable2fa(@AuthenticationPrincipal AgentPrincipal principal) {
        try {
            User user = resolveUser(principal);
            if (user.isTwoFaEnabled()) {
                throw new AuthException(HttpStatus.CONFLICT, "2FA is already enabled.");
            }
            twoFaService.enable(user);
            return ResponseEntity.ok(new Enable2FAResponse(
                    "2FA enabled. A verification code will be sent to your email on every login.",
                    user.getId()
            ));
        } catch (Exception e) {
            log.error("Error in enable2fa for userId={}: {}", principal.getUserId(), e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @PostMapping("/2fa/disable")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Void> disable2fa(@AuthenticationPrincipal AgentPrincipal principal) {
        try {
            twoFaService.disable(resolveUser(principal));
            return ResponseEntity.ok().build();
        } catch (Exception e) {
            log.error("Error in disable2fa for userId={}: {}", principal.getUserId(), e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @PostMapping("/change-password")
    public ResponseEntity<Void> changePassword(@RequestBody ChangePasswordRequest request) {
        try {
            AgentPrincipal principal = (AgentPrincipal) SecurityContextHolder
                    .getContext().getAuthentication().getPrincipal();
            authService.changePassword(principal.getUserId(),
                    request.getCurrentPassword(),
                    request.getNewPassword());
            return ResponseEntity.ok().build();
        } catch (Exception e) {
            log.error("Error in changePassword: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<Void> forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
        try {
            passwordResetService.requestReset(request);
            return ResponseEntity.ok().build();
        } catch (Exception e) {
            log.error("Error in forgotPassword: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @PostMapping("/reset-password")
    public ResponseEntity<Void> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        try {
            passwordResetService.resetPassword(request);
            return ResponseEntity.ok().build();
        } catch (Exception e) {
            log.error("Error in resetPassword: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    private User resolveUser(AgentPrincipal principal) {
        return userRepository.findById(principal.getUserId())
                .orElseThrow(() -> new AuthException(HttpStatus.NOT_FOUND, "User not found."));
    }

    private void clearPendingCookie(HttpServletResponse response) {
        Cookie cookie = new Cookie(TWO_FA_PENDING_COOKIE, "");
        cookie.setHttpOnly(true);
        cookie.setSecure(cookieSecure);
        cookie.setPath("/api/auth");
        cookie.setMaxAge(0);
        response.addCookie(cookie);
    }

    private String extractTokenFromRequest(HttpServletRequest request) {
        if (request.getCookies() != null) {
            for (Cookie c : request.getCookies()) {
                if (AUTH_TOKEN_COOKIE.equals(c.getName())) return c.getValue();
            }
        }
        String header = request.getHeader("Authorization");
        return (header != null && header.startsWith("Bearer ")) ? header.substring(7) : null;
    }
}