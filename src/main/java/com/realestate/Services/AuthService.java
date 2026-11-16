package com.realestate.Services;

import com.realestate.DataObjects.Auth.ChangePasswordRequest;
import com.realestate.DataObjects.Auth.RegisterAdminRequest;
import com.realestate.DataObjects.Auth.RegisterAgencyRequest;
import com.realestate.DataObjects.Auth.SetupTokenResponse;
import com.realestate.Exceptions.AuthException;
import com.realestate.Models.Agency;
import com.realestate.Models.Role;
import com.realestate.Models.SignupVerificationToken;
import com.realestate.Models.User;
import com.realestate.Repositories.AgencyRepository;
import com.realestate.Repositories.RoleRepository;
import com.realestate.Repositories.SignupVerificationTokenRepository;
import com.realestate.Repositories.UserRepository;
import com.realestate.Security.AgentPrincipal;
import com.realestate.Security.JwtUtil;
import jakarta.mail.MessagingException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {
    

    private final UserRepository                    userRepository;
    private final AgencyRepository                  agencyRepository;
    private final RoleRepository                    roleRepository;
    private final SignupVerificationTokenRepository tokenRepository;
    private final PasswordEncoder                   passwordEncoder;
    private final JwtUtil                           jwtUtil;
    private final MailService                       mailService;


    @Transactional
    public SetupTokenResponse registerAdmin(RegisterAdminRequest req) {
        validatePassword(req.getPassword());


        Optional<SetupTokenResponse> resume = checkExistingUsername(req);
        if (resume.isPresent()) return resume.get();

        if (userRepository.existsByUsername(req.getUsername())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This username is already taken");
        }

        Role adminRole = roleRepository.findById(1L)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "ADMIN role not found"));

        User admin = new User();
        admin.setFirstName(req.getFirstName());
        admin.setLastName(req.getLastName());
        admin.setUsername(req.getUsername());
        admin.setEmail(req.getEmail());
        admin.setPassword(passwordEncoder.encode(req.getPassword()));
        admin.setPhone(req.getPhone());
        admin.setRole(new HashSet<>(Set.of(adminRole)));
        admin = userRepository.save(admin);

        return new SetupTokenResponse(jwtUtil.generateSetupToken(admin.getId()));
    }

    @Transactional
    public Map<String, String> registerAgency(RegisterAgencyRequest req) {
        User admin = resolveAdminFromSetupToken(req.getSetupToken());

        if (agencyRepository.existsByEmail(req.getAgencyEmail())) {
            throw new AuthException(HttpStatus.CONFLICT, "This agency email is already registered.", "agencyEmail");
        }

        Agency agency = new Agency();
        agency.setName(req.getAgencyName());
        agency.setEmail(req.getAgencyEmail());
        agency.setPhone(req.getAgencyPhone());
        agency.setAddress(req.getAgencyAddress());
        if (req.getAgencyNipt() != null && !req.getAgencyNipt().isBlank()) {
            agency.setNipt(req.getAgencyNipt());
        }
        agency = agencyRepository.save(agency);

        admin.setAgency(agency);
        userRepository.save(admin);
        sendVerificationEmail(admin);
        try {
            mailService.sendNewRegistrationNotification(
                    admin.getFirstName() + " " + admin.getLastName(),
                    admin.getEmail(),
                    agency.getName(),
                    agency.getEmail()
            );
        } catch (MessagingException e) {
            log.warn("Failed to send internal registration notification: {}", e.getMessage());
        }
        return Map.of("email", admin.getEmail(), "username", admin.getUsername());
    }

    @Transactional
    public void verifyEmail(String rawToken) {
        String tokenHash = hashToken(rawToken);

        SignupVerificationToken token = tokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid verification token"));

        if (token.isUsed()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Token already used");
        }
        if (token.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Token expired");
        }

        token.setUsed(true);
        tokenRepository.save(token);
        User user = token.getUser();
        user.setEmailVerified(true);
        userRepository.save(user);
    }

    @Transactional
    public void resendVerification(String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Account not found"));

        if (user.isEmailVerified()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Email already verified. Please log in");
        }
        if (user.getAgency() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Complete agency registration first");
        }

        tokenRepository.deleteByUserId(user.getId());
        sendVerificationEmail(user);
    }


    private Optional<SetupTokenResponse> checkExistingUsername(RegisterAdminRequest req) {
        return userRepository.findByUsername(req.getUsername()).map(existing -> {
            boolean sameEmail = existing.getEmail().equalsIgnoreCase(req.getEmail());

            if (!sameEmail) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "This username is already taken");
            }
            if (existing.getAgency() != null) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "An account with this username already exists. Please log in.");
            }
            return new SetupTokenResponse(jwtUtil.generateSetupToken(existing.getId()));
        });
    }

    private User resolveAdminFromSetupToken(String setupToken) {
        if (!jwtUtil.isTokenValid(setupToken) || !jwtUtil.isSetupToken(setupToken)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid or expired setup token");
        }
        Long userId = jwtUtil.extractUserId(setupToken);
        User admin = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
        if (admin.getAgency() != null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Agency already registered for this account");
        }
        return admin;
    }

    private void sendVerificationEmail(User user) {
        String rawToken  = generateRawToken();
        String tokenHash = hashToken(rawToken);

        SignupVerificationToken verificationToken = new SignupVerificationToken();
        verificationToken.setTokenHash(tokenHash);
        verificationToken.setExpiresAt(LocalDateTime.now().plusHours(1));
        verificationToken.setUser(user);
        tokenRepository.save(verificationToken);

        try {
            mailService.sendVerificationEmail(
                    user.getEmail(), rawToken,
                    user.getFirstName() + " " + user.getLastName());
        } catch (MessagingException e) {
            log.warn("Failed to send verification email to {}: {}", user.getEmail(), e.getMessage());
        }
    }

    private void validatePassword(String password) {
        if (password.length() < 8
                || !password.matches(".*[a-zA-Z].*")
                || !password.matches(".*[0-9].*")
                || !password.matches(".*[^a-zA-Z0-9].*")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Password must be at least 8 characters and include a letter, a number, and a special character");
        }
    }

    private String generateRawToken() {
        byte[] bytes = new byte[32];
        new SecureRandom().nextBytes(bytes);
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) sb.append(String.format("%02x", b));
        return sb.toString();
    }

    private String hashToken(String rawToken) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(rawToken.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : hash) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 not available", e);
        }
    }
    @Transactional
    public void changePassword(Long userId, String currentPassword, String newPassword) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

        if (!passwordEncoder.matches(currentPassword, user.getPassword())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Current password is incorrect");
        }

        validatePassword(newPassword);
        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);
    }
}
