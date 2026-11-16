package com.realestate.Services;

import com.realestate.DataObjects.User.AgentProfileDTO;
import com.realestate.DataObjects.User.AgentSetupRequest;
import com.realestate.DataObjects.User.CreateUserRequest;
import com.realestate.DataObjects.User.SpecialtyDto;
import com.realestate.DataObjects.User.UpdateAgentProfileRequest;
import com.realestate.DataObjects.User.UpdateUserRequest;
import com.realestate.DataObjects.User.UserResponse;
import com.realestate.Exceptions.AuthException;
import com.realestate.Models.Agency;
import com.realestate.Models.AgentProfile;
import com.realestate.Models.Role;
import com.realestate.Models.Specialty;
import com.realestate.Models.User;
import com.realestate.Repositories.AgencyRepository;
import com.realestate.Repositories.AgentProfileRepository;
import com.realestate.Repositories.RoleRepository;
import com.realestate.Repositories.SpecialtyRepository;
import com.realestate.Repositories.UserRepository;
import com.realestate.Security.JwtUtil;
import jakarta.mail.MessagingException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.data.redis.core.RedisTemplate;

import java.util.HashSet;
import java.util.Map;

import java.util.List;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository          userRepository;
    private final AgencyRepository        agencyRepository;
    private final RoleRepository          roleRepository;
    private final AgentProfileRepository  agentProfileRepository;
    private final SpecialtyRepository     specialtyRepository;
    private final PasswordEncoder         passwordEncoder;
    private final JwtUtil                 jwtUtil;
    private final MailService             mailService;
    private final RedisTemplate<String, Object> redisTemplate;
    private static final String USER_SESSION_PREFIX = "user:session:";



    @Transactional(readOnly = true)
    @Cacheable(value = "agentListCache", key = "#agencyId")
    public List<UserResponse> getAgentsByAgency(Long agencyId) {
        return userRepository.findByAgencyIdAndRoleAuthority(agencyId, "ROLE_AGENT").stream()
                .map(this::toResponse)
                .collect(java.util.stream.Collectors.toList());
    }

    @Transactional(readOnly = true)
    public UserResponse getAgent(Long agentId, Long agencyId) {
        User agent = findAgentInAgency(agentId, agencyId);
        return toResponse(agent);
    }

    @Transactional
    @CacheEvict(value = "agentListCache", key = "#agencyId")
    public UserResponse createAgent(CreateUserRequest req, Long agencyId) {
        if (userRepository.existsByUsername(req.getUsername())) {
            throw new AuthException(HttpStatus.CONFLICT, "Username already taken.", "username");
        }
        if (userRepository.existsByEmail(req.getEmail())) {
            throw new AuthException(HttpStatus.CONFLICT, "Email already in use.", "email");
        }

        Agency agency = agencyRepository.findById(agencyId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Agency not found"));


        Role agentRole = roleRepository.findByAuthority("ROLE_AGENT")
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "ROLE_AGENT not found in database"));

        User user = new User();
        user.setFirstName(req.getFirstName());
        user.setLastName(req.getLastName());
        user.setUsername(req.getUsername());
        user.setEmail(req.getEmail());
        user.setPhone(req.getPhone());
        user.setAgency(agency);
        user.setRole(new HashSet<>(Set.of(agentRole)));

        if (req.isSendSetupEmail()) {

            user.setPassword(passwordEncoder.encode(generateTempPassword()));
            user = userRepository.save(user);
            sendAgentSetupEmail(user);
        } else {
            if (req.getPassword() == null || req.getPassword().isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Password is required when not sending setup email");
            }
            validatePassword(req.getPassword());
            user.setPassword(passwordEncoder.encode(req.getPassword()));
            user.setEmailVerified(true);
            user = userRepository.save(user);
        }

        AgentProfile profile = new AgentProfile();
        profile.setUser(user);
        agentProfileRepository.save(profile);

        return toResponse(user);
    }



    @Transactional
    @CacheEvict(value = "agentListCache", key = "#agencyId")
    public UserResponse updateAgent(Long agentId, UpdateUserRequest req, Long agencyId) {
        User agent = findAgentInAgency(agentId, agencyId);
        agent.setFirstName(req.getFirstName());
        agent.setLastName(req.getLastName());
        agent.setPhone(req.getPhone());
        agent.setActive(req.isActive());

        if (req.getUsername() != null && !req.getUsername().isBlank()
                && !req.getUsername().equals(agent.getUsername())) {
            if (userRepository.existsByUsername(req.getUsername())) {
                throw new AuthException(HttpStatus.CONFLICT, "Username already taken.", "username");
            }
            agent.setUsername(req.getUsername());
        }

        if (req.getEmail() != null && !req.getEmail().isBlank()
                && !req.getEmail().equals(agent.getEmail())) {
            if (userRepository.existsByEmail(req.getEmail())) {
                throw new AuthException(HttpStatus.CONFLICT, "Email already in use.", "email");
            }
            agent.setEmail(req.getEmail());
        }

        if (req.getNewPassword() != null && !req.getNewPassword().isBlank()) {
            validatePassword(req.getNewPassword());
            agent.setPassword(passwordEncoder.encode(req.getNewPassword()));
        }

        userRepository.save(agent);

        if (agent.hasRole("ROLE_AGENT")) {
            AgentProfile profile = agentProfileRepository.findByUser_Id(agentId)
                    .orElseGet(() -> {
                        AgentProfile p = new AgentProfile();
                        p.setUser(agent);
                        return p;
                    });

            if (req.getPublicTitle() != null)     profile.setPublicTitle(req.getPublicTitle());
            if (req.getSpecialty() != null)        profile.setSpecialty(resolveSpecialty(req.getSpecialty()));
            if (req.getBio() != null)             profile.setBio(req.getBio());
            if (req.getYearsExperience() != null) profile.setYearsExperience(req.getYearsExperience());
            if (req.getLanguagesCsv() != null)    profile.setLanguagesCsv(req.getLanguagesCsv());
            if (req.getAreasCsv() != null)        profile.setAreasCsv(req.getAreasCsv());
            if (req.getLicenseNumber() != null)   profile.setLicenseNumber(req.getLicenseNumber());
            if (req.getLinkedinUrl() != null)     profile.setLinkedinUrl(req.getLinkedinUrl());
            if (req.getInstagramUrl() != null)    profile.setInstagramUrl(req.getInstagramUrl());
            if (req.getFacebookUrl() != null)     profile.setFacebookUrl(req.getFacebookUrl());

            agentProfileRepository.save(profile);
        }

        return toResponse(userRepository.findById(agentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Agent not found")));
    }

    @Transactional
    @CacheEvict(value = "agentListCache", key = "#agencyId")
    public UserResponse updateAgentProfile(Long agentId, UpdateAgentProfileRequest req, Long agencyId) {
        User agent = findAgentInAgency(agentId, agencyId);

        AgentProfile profile = agentProfileRepository.findByUser_Id(agentId)
                .orElseGet(() -> {
                    AgentProfile p = new AgentProfile();
                    p.setUser(agent);
                    return p;
                });

        if (req.getPublicTitle() != null)     profile.setPublicTitle(req.getPublicTitle());
        if (req.getSpecialty() != null)        profile.setSpecialty(resolveSpecialty(req.getSpecialty()));
        if (req.getBio() != null)             profile.setBio(req.getBio());
        if (req.getYearsExperience() != null) profile.setYearsExperience(req.getYearsExperience());
        if (req.getLanguagesCsv() != null)    profile.setLanguagesCsv(req.getLanguagesCsv());
        if (req.getAreasCsv() != null)        profile.setAreasCsv(req.getAreasCsv());
        if (req.getLicenseNumber() != null)   profile.setLicenseNumber(req.getLicenseNumber());
        if (req.getLinkedinUrl() != null)     profile.setLinkedinUrl(req.getLinkedinUrl());
        if (req.getInstagramUrl() != null)    profile.setInstagramUrl(req.getInstagramUrl());
        if (req.getFacebookUrl() != null)     profile.setFacebookUrl(req.getFacebookUrl());

        agentProfileRepository.save(profile);
        return toResponse(userRepository.findById(agentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Agent not found")));
    }

    @Transactional
    @CacheEvict(value = "agentListCache", key = "#agencyId")
    public void deleteAgent(Long agentId, Long agencyId) {
        User agent = findAgentInAgency(agentId, agencyId);
        redisTemplate.delete(USER_SESSION_PREFIX + agentId);
        userRepository.delete(agent);
    }

    @Transactional
    @CacheEvict(value = "agentListCache", key = "#agencyId")
    public void deactivateAgent(Long agentId, Long agencyId) {
        User agent = findAgentInAgency(agentId, agencyId);
        agent.setActive(false);
        redisTemplate.delete(USER_SESSION_PREFIX + agentId);
        userRepository.save(agent);
    }
    @Transactional
    public void completeSetup(AgentSetupRequest req) {
        if (!jwtUtil.isTokenValid(req.getSetupToken()) || !jwtUtil.isSetupToken(req.getSetupToken())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid or expired setup token");
        }
        Long userId = jwtUtil.extractUserId(req.getSetupToken());
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

        if (user.isEmailVerified()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Setup already completed");
        }

        validatePassword(req.getPassword());
        user.setPassword(passwordEncoder.encode(req.getPassword()));
        user.setEmailVerified(true);
        userRepository.save(user);
    }

    public Map<String, String> getSetupInfo(String token) {
        if (!jwtUtil.isTokenValid(token) || !jwtUtil.isSetupToken(token)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid or expired setup token");
        }
        Long userId = jwtUtil.extractUserId(token);
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
        return Map.of(
                "username",  user.getUsername(),
                "firstName", user.getFirstName(),
                "lastName",  user.getLastName()
        );
    }

    private User findAgentInAgency(Long agentId, Long agencyId) {
        User agent = userRepository.findById(agentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Agent not found"));
        if (agent.getAgency() == null || !agent.getAgency().getId().equals(agencyId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Agent does not belong to your agency");
        }
        return agent;
    }

    private Specialty resolveSpecialty(String name) {
        return specialtyRepository.findByName(name)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Specialty not found"));
    }

    private void sendAgentSetupEmail(User user) {
        String setupToken = jwtUtil.generateSetupToken(user.getId());
        try {
            mailService.sendAgentSetupEmail(user.getEmail(), setupToken,
                    user.getFirstName() + " " + user.getLastName());
        } catch (MessagingException e) {
            log.warn("Failed to send setup email to {}: {}", user.getEmail(), e.getMessage());
        }
    }

    private UserResponse toResponse(User user) {
        AgentProfile profile = user.getAgentProfile();

        AgentProfileDTO agentProfileDTO = profile == null ? null : AgentProfileDTO.builder()
                                                                   .id(profile.getId())
                                                                   .photoUrl(profile.getPhotoUrl())
                                                                   .publicTitle(profile.getPublicTitle())
                                                                   .specialty(profile.getSpecialty() != null
                                                                              ? new SpecialtyDto(profile.getSpecialty().getId(), profile.getSpecialty().getName())
                                                                              : null)
                                                                   .bio(profile.getBio())
                                                                   .yearsExperience(profile.getYearsExperience())
                                                                   .languagesCsv(profile.getLanguagesCsv())
                                                                   .areasCsv(profile.getAreasCsv())
                                                                   .licenseNumber(profile.getLicenseNumber())
                                                                   .linkedinUrl(profile.getLinkedinUrl())
                                                                   .instagramUrl(profile.getInstagramUrl())
                                                                   .facebookUrl(profile.getFacebookUrl())
                                                                   .build();

        return UserResponse.builder()
                .id(user.getId())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .username(user.getUsername())
                .email(user.getEmail())
                .phone(user.getPhone())
                .role(user.getPrimaryRole())
                .agencyId(user.getAgency() != null ? user.getAgency().getId() : null)
                .agencyName(user.getAgency() != null ? user.getAgency().getName() : null)
                .active(user.isActive())
                .twoFaEnabled(user.isTwoFaEnabled())
                .createdAt(user.getCreatedAt())
                .updatedAt(user.getUpdatedAt())
                .agentProfile(agentProfileDTO)
                .build();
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

    private String generateTempPassword() {
        return java.util.UUID.randomUUID().toString().replace("-", "").substring(0, 16) + "Aa1!";
    }


}
