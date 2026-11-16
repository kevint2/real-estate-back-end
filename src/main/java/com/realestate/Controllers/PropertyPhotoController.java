package com.realestate.Controllers;

import com.realestate.Models.Property;
import com.realestate.Models.PropertyPhoto;
import com.realestate.Repositories.PropertyPhotoRepository;
import com.realestate.Repositories.PropertyRepository;
import com.realestate.Services.ImageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.CacheManager;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/api/property/{propertyId}/photos")
@RequiredArgsConstructor
public class PropertyPhotoController {

    private final PropertyPhotoRepository photoRepository;
    private final PropertyRepository propertyRepository;
    private final ImageService imageService;
    private final CacheManager cacheManager;

    @Value("${app.upload-dir}")
    private String uploadDir;

    @PostMapping("/upload")
    public ResponseEntity<Map<String, Object>> upload(
            @PathVariable Long propertyId,
            @RequestParam("file") MultipartFile file) {
        try {
            Property property = propertyRepository.findById(propertyId)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Property not found"));

            List<PropertyPhoto> existing = photoRepository.findByPropertyIdOrderByImagePositionAsc(propertyId);
            boolean isFirst = existing.isEmpty();

            PropertyPhoto photo = new PropertyPhoto();
            photo.setProperty(property);
            photo.setImagePosition(existing.size());
            photo.setPrimary(isFirst);
            photo = photoRepository.saveAndFlush(photo);

            String originalFilename = file.getOriginalFilename();
            String baseName = "img_id_" + photo.getId() + originalFilename.substring(originalFilename.indexOf("."));
            String fileName = imageService.changeExtensionToWebp(baseName);

            Path dir = Paths.get(uploadDir);
            Files.createDirectories(dir);
            Files.write(dir.resolve(fileName), imageService.toWebp(file));

            photo.setFileName(fileName);
            photoRepository.save(photo);

            evictPropertyCaches(property.getAgency().getId(), propertyId);

            return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
                    "id", photo.getId(),
                    "fileName", fileName,
                    "isPrimary", photo.isPrimary()
            ));
        } catch (ResponseStatusException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error uploading photo for propertyId={}", propertyId, e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @DeleteMapping("/{photoId}")
    public ResponseEntity<Void> delete(
            @PathVariable Long propertyId,
            @PathVariable Long photoId) throws IOException {

        PropertyPhoto photo = photoRepository.findById(photoId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Photo not found"));

        if (!photo.getProperty().getId().equals(propertyId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }

        Long agencyId = photo.getProperty().getAgency().getId();

        Path filePath = Paths.get(uploadDir).resolve(photo.getFileName());
        Files.deleteIfExists(filePath);

        boolean wasPrimary = photo.isPrimary();
        photoRepository.delete(photo);

        if (wasPrimary) {
            List<PropertyPhoto> remaining = photoRepository.findByPropertyIdOrderByImagePositionAsc(propertyId);
            if (!remaining.isEmpty()) {
                remaining.get(0).setPrimary(true);
                photoRepository.save(remaining.get(0));
            }
        }

        evictPropertyCaches(agencyId, propertyId);

        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{photoId}/primary")
    @Transactional
    public ResponseEntity<Void> setPrimary(
            @PathVariable Long propertyId,
            @PathVariable Long photoId) {

        PropertyPhoto photo = photoRepository.findById(photoId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Photo not found"));

        if (!photo.getProperty().getId().equals(propertyId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }

        photoRepository.clearPrimaryForProperty(propertyId);
        photo.setPrimary(true);
        photoRepository.save(photo);

        evictPropertyCaches(photo.getProperty().getAgency().getId(), propertyId);

        return ResponseEntity.noContent().build();
    }

    private void evictPropertyCaches(Long agencyId, Long propertyId) {
        cacheManager.getCache("publicSiteData").evict(agencyId);
        cacheManager.getCache("publicProperties").evict(String.valueOf(agencyId));
        cacheManager.getCache("publicProperty").evict(agencyId + "_" + propertyId);
    }
}
