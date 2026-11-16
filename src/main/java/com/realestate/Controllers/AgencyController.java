package com.realestate.Controllers;

import com.realestate.DataObjects.Agency.AgencyDTO;
import com.realestate.DataObjects.Agency.UpdateAgencyRequest;
import com.realestate.Security.AgentPrincipal;
import com.realestate.Services.AgencyService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@Slf4j
@RestController
@RequestMapping("/api/agency")
@RequiredArgsConstructor
public class AgencyController {

    private final AgencyService agencyService;

    @GetMapping("/{agencyId}")
    public ResponseEntity<AgencyDTO> getAgency(@PathVariable Long agencyId) {
        AgentPrincipal principal = (AgentPrincipal) SecurityContextHolder
                .getContext().getAuthentication().getPrincipal();

        if (!principal.getAgencyId().equals(agencyId)) {
            return ResponseEntity.status(403).build();
        }

        return ResponseEntity.ok(agencyService.getAgency(agencyId));
    }

    @PutMapping("/{agencyId}")
    public ResponseEntity<AgencyDTO> updateAgency(@PathVariable Long agencyId,
                                                  @RequestBody UpdateAgencyRequest request) {
        AgentPrincipal principal = (AgentPrincipal) SecurityContextHolder
                .getContext().getAuthentication().getPrincipal();

        if (!principal.getAgencyId().equals(agencyId)) {
            return ResponseEntity.status(403).build();
        }

        return ResponseEntity.ok(agencyService.updateAgency(agencyId, request));
    }

    @PostMapping("/{agencyId}/logo")
    public ResponseEntity<AgencyDTO> uploadLogo(
            @PathVariable Long agencyId,
            @RequestParam("file") MultipartFile file) {

        try {
            AgentPrincipal principal = (AgentPrincipal) SecurityContextHolder
                    .getContext().getAuthentication().getPrincipal();

            if (!principal.getAgencyId().equals(agencyId)) {
                return ResponseEntity.status(403).build();
            }

            return ResponseEntity.ok(agencyService.uploadLogo(agencyId, file));

        } catch (Exception e) {
            log.error("Error in uploadLogo for agencyId={}: {}", agencyId, e.getMessage(), e);
            return ResponseEntity.status(500).build();
        }
    }
}
