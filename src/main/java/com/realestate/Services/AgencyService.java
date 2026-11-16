package com.realestate.Services;

import com.realestate.DataObjects.Agency.AgencyDTO;
import com.realestate.DataObjects.Agency.UpdateAgencyRequest;
import com.realestate.Models.Agency;
import com.realestate.Repositories.AgencyRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AgencyService {

    private final AgencyRepository agencyRepository;
    private final ImageService imageService;

    @Value("${app.upload-dir}")
    private String uploadDir;

    public AgencyDTO getAgency(Long agencyId) {
        Agency agency = agencyRepository.findById(agencyId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Agency not found"));
        return toDto(agency);
    }

    @Transactional
    public AgencyDTO updateAgency(Long agencyId, UpdateAgencyRequest request) {
        Agency agency = agencyRepository.findById(agencyId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Agency not found"));

        agency.setName(request.getAgencyName());
        agency.setEmail(request.getAgencyEmail());
        agency.setPhone(request.getAgencyPhone());
        agency.setNipt(request.getAgencyNipt());
        agency.setAddress(request.getAgencyAddress());

        agency = agencyRepository.save(agency);
        return toDto(agency);
    }

    @Transactional
    public AgencyDTO uploadLogo(Long agencyId, MultipartFile file) throws IOException {
        Agency agency = agencyRepository.findById(agencyId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Agency not found"));

        String fileName = UUID.randomUUID() + ".webp";

        Path dir = Paths.get(uploadDir);
        Files.createDirectories(dir);
        Files.write(dir.resolve(fileName), imageService.toWebp(file));

        if (agency.getLogoUrl() != null) {
            String oldFile = agency.getLogoUrl().substring(agency.getLogoUrl().lastIndexOf("/") + 1);
            Files.deleteIfExists(dir.resolve(oldFile));
        }

        agency.setLogoUrl("/realestate/PropertyPhotos/" + fileName);
        agencyRepository.save(agency);
        return toDto(agency);
    }

    private AgencyDTO toDto(Agency agency) {
        return AgencyDTO.builder()
                .id(agency.getId())
                .name(agency.getName())
                .email(agency.getEmail())
                .phone(agency.getPhone())
                .nipt(agency.getNipt())
                .address(agency.getAddress())
                .logoUrl(agency.getLogoUrl())
                .build();
    }
}
