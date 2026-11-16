package com.realestate.Services;

import com.realestate.DataObjects.Auth.ForgotPasswordRequest;
import com.realestate.DataObjects.Auth.ResetPasswordRequest;
import com.realestate.Exceptions.AuthException;
import com.realestate.Models.PasswordResetToken;
import com.realestate.Models.User;
import com.realestate.Repositories.PasswordResetTokenRepository;
import com.realestate.Repositories.UserRepository;
import jakarta.mail.MessagingException;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.security.MessageDigest;
import java.nio.charset.StandardCharsets;

@Service
@RequiredArgsConstructor
public class PasswordResetService {

    private final UserRepository userRepository;
    private final PasswordResetTokenRepository tokenRepository;
    private final MailService mailService;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public void requestReset(ForgotPasswordRequest req) {

        userRepository.findByUsername(req.getUsername()).ifPresent(user -> {
            tokenRepository.invalidateAllForUser(user);

            String rawToken = generateRawToken();
            String hash = sha256(rawToken);

            PasswordResetToken token = new PasswordResetToken();
            token.setUser(user);
            token.setTokenHash(hash);
            token.setExpiresAt(LocalDateTime.now().plusHours(1));
            tokenRepository.save(token);

            try {
                mailService.sendPasswordResetEmail(user.getEmail(), rawToken, user.getFirstName());
            } catch (MessagingException ignored) {}
        });
    }

    @Transactional
    public void resetPassword(ResetPasswordRequest req) {
        String hash = sha256(req.getToken());

        PasswordResetToken token = tokenRepository.findByTokenHash(hash)
                .orElseThrow(() -> new AuthException(HttpStatus.BAD_REQUEST, "Invalid or expired reset link."));

        if (token.isUsed() || token.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new AuthException(HttpStatus.BAD_REQUEST, "This reset link has expired or already been used.");
        }

        User user = token.getUser();

        if (passwordEncoder.matches(req.getNewPassword(), user.getPassword())) {
            throw new AuthException(HttpStatus.CONFLICT, "New password must be different from your current password.");
        }
        validatePassword(req.getNewPassword());
        user.setPassword(passwordEncoder.encode(req.getNewPassword()));
        userRepository.save(user);

        token.setUsed(true);
        tokenRepository.save(token);
    }

    private String generateRawToken() {
        byte[] bytes = new byte[32];
        new SecureRandom().nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String sha256(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(hash);
        } catch (Exception e) {
            throw new RuntimeException("Hashing failed", e);
        }
    }
    private void validatePassword(String password) {
        if (password.length() < 8
                || !password.matches(".*[a-zA-Z].*")
                || !password.matches(".*[0-9].*")
                || !password.matches(".*[^a-zA-Z0-9].*")) {
            throw new AuthException(HttpStatus.BAD_REQUEST,
                    "Password must be at least 8 characters and include a letter, a number, and a special character");
        }
    }
}