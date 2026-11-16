package com.realestate.Controllers;

import com.realestate.DataObjects.Client.ClientResponse;
import com.realestate.DataObjects.Client.CreateClientRequest;
import com.realestate.DataObjects.Client.UpdateClientRequest;
import com.realestate.Security.AgentPrincipal;
import com.realestate.Services.ClientService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Caching;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/clients")
@RequiredArgsConstructor
public class ClientController {

    @Autowired
    public ClientService clientService;

    @GetMapping
    @PreAuthorize("hasAnyRole('ROLE_ADMIN', 'ROLE_AGENT')")
    public List<ClientResponse> getAll(@AuthenticationPrincipal AgentPrincipal principal) {
        return clientService.getAllByAgency(
                principal.getAgencyId(),
                principal.getUserId(),
                principal.getRole()
        );
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ROLE_ADMIN', 'ROLE_AGENT')")
    public ClientResponse getById(
            @PathVariable Long id,
            @AuthenticationPrincipal AgentPrincipal principal) {
        return clientService.getById(id, principal.getAgencyId());
    }

    @Caching(evict = {
            @CacheEvict(value = "dashboardStatsCache", allEntries = true),
            @CacheEvict(value = "publicSiteData", key = "#principal.agencyId")
    })
    @PostMapping
    @PreAuthorize("hasAnyRole('ROLE_ADMIN', 'ROLE_AGENT')")
    public ResponseEntity<List<ClientResponse>> create(
            @Valid @RequestBody CreateClientRequest req,
            @AuthenticationPrincipal AgentPrincipal principal) {
        try {
            if (!principal.getRole().equals("ROLE_ADMIN") && !principal.getRole().equals("ROLE_MASTER")) {
                req.getPropertyAgentPairs().forEach(pair -> {
                    if (pair.getAgentId() == null) pair.setAgentId(principal.getUserId());
                });
            }

            return ResponseEntity.status(201)
                    .body(clientService.create(req, principal.getAgencyId()));
        } catch (Exception e) {
            log.error("Error in create client for agencyId={}", principal.getAgencyId(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ROLE_ADMIN', 'ROLE_AGENT')")
    public List<ClientResponse> update(
            @PathVariable Long id,
            @Valid @RequestBody UpdateClientRequest req,
            @AuthenticationPrincipal AgentPrincipal principal) {
        return clientService.update(id, req, principal.getAgencyId());
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ROLE_ADMIN', 'ROLE_AGENT')")
    public ResponseEntity<Void> delete(
            @PathVariable Long id,
            @AuthenticationPrincipal AgentPrincipal principal) {
        clientService.delete(id, principal.getAgencyId());
        return ResponseEntity.noContent().build();
    }
}