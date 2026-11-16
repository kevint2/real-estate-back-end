package com.realestate.Services;

import com.realestate.Exceptions.AuthException;
import com.realestate.Models.User;
import com.realestate.Repositories.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class TwoFaService {

    private static final String TWO_FA_PREFIX      = "2fa:";
    private static final long   CODE_TTL_MINUTES   = 5;

    private final UserRepository                userRepository;
    private final MailService                   mailService;
    private final RedisTemplate<String, Object> redisTemplate;

    @Transactional
    public void enable(User user) {
        user.setTwoFaEnabled(true);
        userRepository.save(user);
        log.info("2FA enabled for user {}", user.getEmail());
    }

    @Transactional
    public void disable(User user) {
        user.setTwoFaEnabled(false);
        userRepository.save(user);
        redisTemplate.delete(TWO_FA_PREFIX + user.getId());
        log.info("2FA disabled for user {}", user.getEmail());
    }

    public void generateAndSendCode(User user) {
        String code = generateCode();

        // Store in Redis with TTL â€” auto-expires, no DB needed
        redisTemplate.opsForValue().set(
                TWO_FA_PREFIX + user.getId(),
                code,
                CODE_TTL_MINUTES,
                TimeUnit.MINUTES
        );

        try {
            mailService.send2FACode(
                    user.getEmail(),
                    user.getFirstName() + " " + user.getLastName(),
                    code);
            log.info("2FA code sent via email to {}", user.getEmail());
        } catch (Exception e) {
            // Clean up Redis key if email fails â€” user cannot verify a code they never received
            redisTemplate.delete(TWO_FA_PREFIX + user.getId());
            log.error("Failed to send 2FA email to {}: {}", user.getEmail(), e.getMessage());
            throw new AuthException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "Failed to send verification code. Please try again.");
        }
    }

    public boolean verifyCode(User user, String submittedCode) {
        String key = TWO_FA_PREFIX + user.getId();
        Object stored = redisTemplate.opsForValue().get(key);

        if (stored == null) {
            throw new AuthException(HttpStatus.UNAUTHORIZED,
                    "Verification code expired or not found. Please log in again.");
        }

        if (!stored.toString().equals(submittedCode)) {
            return false;
        }

        redisTemplate.delete(key);
        return true;
    }

    private String generateCode() {
        int code = 1000 + new SecureRandom().nextInt(9000);
        return String.valueOf(code);
    }
}