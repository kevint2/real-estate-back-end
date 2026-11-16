package com.realestate.Controllers;

import com.realestate.Models.AgentProfile;
import com.realestate.Models.User;
import com.realestate.Repositories.AgentProfileRepository;
import com.realestate.Repositories.UserRepository;
import com.realestate.Security.AgentPrincipal;
import com.realestate.Services.ImageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.CacheManager;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Map;
import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/api/users/profile")
@RequiredArgsConstructor
public class UserProfileController {

    private final AgentProfileRepository agentProfileRepository;
    private final UserRepository userRepository;
    private final ImageService imageService;
    private final CacheManager cacheManager;

    @Value("${app.upload-dir}")
    private String uploadDir;

    @PostMapping("/me/photo")
    public ResponseEntity<Map<String, Object>> uploadMyPhoto(
            @RequestParam("file") MultipartFile file,
            @AuthenticationPrincipal AgentPrincipal principal) {
        try {
            Long userId = principal.getUserId();

            User user = userRepository.findById(userId)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

            AgentProfile profile = agentProfileRepository.findByUser_Id(userId)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Agent profile not found"));

            String fileName = UUID.randomUUID() + ".webp";
            Long agencyId = user.getAgency().getId();

            Path dir = Paths.get(uploadDir)
                    .resolve("agents")
                    .resolve(String.valueOf(agencyId))
                    .resolve(String.valueOf(userId));

            Files.createDirectories(dir);
            Files.write(dir.resolve(fileName), imageService.toWebp(file));

            if (profile.getPhotoUrl() != null && !profile.getPhotoUrl().isBlank()) {
                String oldRelative = profile.getPhotoUrl().replace("/realestate/PropertyPhotos/", "");
                Path oldPath = Paths.get(uploadDir).resolve(oldRelative);
                Files.deleteIfExists(oldPath);
            }

            String publicUrl = "/realestate/PropertyPhotos/agents/" + agencyId + "/" + userId + "/" + fileName;
            profile.setPhotoUrl(publicUrl);
            agentProfileRepository.save(profile);

            evictAgentCaches(agencyId, userId);

            return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
                    "userId", userId,
                    "photoUrl", publicUrl
            ));
        } catch (ResponseStatusException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error uploading photo for userId={}", principal.getUserId(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @DeleteMapping("/me/photo")
    public ResponseEntity<Void> deleteMyPhoto(
            @AuthenticationPrincipal AgentPrincipal principal) throws IOException {

        Long userId = principal.getUserId();

        AgentProfile profile = agentProfileRepository.findByUser_Id(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Agent profile not found"));

        if (profile.getPhotoUrl() != null && !profile.getPhotoUrl().isBlank()) {
            String relative = profile.getPhotoUrl().replace("/realestate/PropertyPhotos/", "");
            Path filePath = Paths.get(uploadDir).resolve(relative);
            Files.deleteIfExists(filePath);
        }

        Long agencyId = profile.getUser().getAgency().getId();

        profile.setPhotoUrl(null);
        agentProfileRepository.save(profile);

        evictAgentCaches(agencyId, userId);

        return ResponseEntity.noContent().build();
    }

    private void evictAgentCaches(Long agencyId, Long userId) {
        cacheManager.getCache("publicSiteData").evict(agencyId);
        cacheManager.getCache("publicAgents").evict(agencyId);
        cacheManager.getCache("publicAgent").evict(agencyId + "_" + userId);
    }
}
