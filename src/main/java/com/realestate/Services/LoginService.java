package com.realestate.Services;

import com.realestate.DataObjects.Auth.AuthResponse;
import com.realestate.DataObjects.Auth.LoginRequest;
import com.realestate.Models.User;
import com.realestate.Repositories.UserRepository;
import com.realestate.Security.JwtUtil;
import com.realestate.Exceptions.AuthException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class LoginService {

    private static final String TOKEN_BLACKLIST_PREFIX = "token:blacklist:";
    private static final String USER_SESSION_PREFIX    = "user:session:";
    private static final long   TOKEN_TTL_HOURS        = 24;

    private final UserRepository                userRepository;
    private final PasswordEncoder               passwordEncoder;
    private final JwtUtil                       jwtUtil;
    private final TwoFaService                  twoFaService;
    private final RedisTemplate<String, Object> redisTemplate;


    @Transactional
    public AuthResponse login(LoginRequest req) {
        User user = userRepository.findByUsername(req.getUsername())
                .orElseThrow(() -> new AuthException(HttpStatus.UNAUTHORIZED, "Invalid username or password."));

        if (!user.isActive()) {
            throw new AuthException(HttpStatus.UNAUTHORIZED, "Account is deactivated. Contact your administrator.");
        }

        if (!passwordEncoder.matches(req.getPassword(), user.getPassword())) {
            throw new AuthException(HttpStatus.UNAUTHORIZED, "Invalid username or password.");
        }

        if (user.hasRole("ROLE_ADMIN")) {
            if (user.getAgency() == null) {
                return AuthResponse.builder()
                        .requiresAgencyRegistration(true)
                        .setupToken(jwtUtil.generateSetupToken(user.getId()))
                        .userId(user.getId())
                        .email(user.getEmail())
                        .build();
            }
            if (!user.isEmailVerified()) {
                throw new AuthException(HttpStatus.FORBIDDEN,
                        "Your email address has not been verified. Please check your inbox.",
                        "requiresEmailVerification");
            }
        }

        if (user.isTwoFaEnabled()) {
            if (req.getTwoFaCode() == null || req.getTwoFaCode().isBlank()) {
                twoFaService.generateAndSendCode(user);
                return AuthResponse.builder()
                        .requires2FA(true)
                        .userId(user.getId())
                        .build();
            }
            if (!twoFaService.verifyCode(user, req.getTwoFaCode())) {
                throw new AuthException(HttpStatus.UNAUTHORIZED, "Invalid 2FA code.");
            }
        }

        return issueToken(user);
    }

    public void logout(String token) {
        try {
            long remainingMs = jwtUtil.extractExpiration(token).getTime() - System.currentTimeMillis();
            if (remainingMs > 0) {
                redisTemplate.opsForValue().set(
                        TOKEN_BLACKLIST_PREFIX + token,
                        "blacklisted",
                        remainingMs,
                        TimeUnit.MILLISECONDS
                );
                log.debug("Token blacklisted, expires in {}ms", remainingMs);
            }
        } catch (Exception e) {
            log.warn("Logout: could not blacklist token â€” {}", e.getMessage());
        }
    }

    public boolean isTokenBlacklisted(String token) {
        try {
            return Boolean.TRUE.equals(redisTemplate.hasKey(TOKEN_BLACKLIST_PREFIX + token));
        } catch (Exception e) {
            log.warn("Redis unavailable â€” blacklist check skipped for this request");
            return false;
        }
    }

    private AuthResponse issueToken(User user) {
        Long   agencyId = (user.getAgency() != null) ? user.getAgency().getId() : null;
        String role     = user.getPrimaryRole();
        String token    = jwtUtil.generateToken(user.getEmail(), agencyId, user.getId(), role);

        try {
            String sessionKey = USER_SESSION_PREFIX + user.getId();
            redisTemplate.opsForHash().put(sessionKey, "email",    user.getEmail());
            redisTemplate.opsForHash().put(sessionKey, "role",     role);
            redisTemplate.opsForHash().put(sessionKey, "agencyId", agencyId != null ? agencyId.toString() : "");
            redisTemplate.expire(sessionKey, TOKEN_TTL_HOURS, TimeUnit.HOURS);
        } catch (Exception e) {
            log.warn("Redis unavailable â€” session not cached for user {}: {}", user.getId(), e.getMessage());
        }

        return AuthResponse.builder()
                .token(token)
                .userId(user.getId())
                .email(user.getEmail())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .role(role)
                .agencyId(agencyId)
                .build();
    }
    public boolean isSessionValid(Long userId) {
        try {
            return Boolean.TRUE.equals(redisTemplate.hasKey(USER_SESSION_PREFIX + userId));
        } catch (Exception e) {
            log.warn("Redis unavailable â€” session check skipped for user {}", userId);
            return true;
        }
    }
}