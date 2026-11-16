package com.realestate.Controllers;

import com.realestate.DataObjects.User.AgentSetupRequest;
import com.realestate.DataObjects.User.CreateUserRequest;
import com.realestate.DataObjects.User.UpdateAgentProfileRequest;
import com.realestate.DataObjects.User.UpdateUserRequest;
import com.realestate.DataObjects.User.UserResponse;
import com.realestate.Security.AgentPrincipal;
import com.realestate.Services.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @GetMapping
    @PreAuthorize("hasAnyRole('ROLE_ADMIN', 'ROLE_MASTER')")
    public ResponseEntity<List<UserResponse>> getAgents(
            @AuthenticationPrincipal AgentPrincipal principal) {
        return ResponseEntity.ok(userService.getAgentsByAgency(principal.getAgencyId()));
    }

    @GetMapping("/profile/me")
    @PreAuthorize("hasRole('ROLE_AGENT')")
    public ResponseEntity<UserResponse> getMyProfile(
            @AuthenticationPrincipal AgentPrincipal principal) {
        return ResponseEntity.ok(userService.getAgent(principal.getUserId(), principal.getAgencyId()));
    }

    @PutMapping("/profile/me")
    @PreAuthorize("hasRole('ROLE_AGENT')")
    public ResponseEntity<UserResponse> updateMyProfile(
            @RequestBody UpdateUserRequest req,
            @AuthenticationPrincipal AgentPrincipal principal) {
        return ResponseEntity.ok(userService.updateAgent(principal.getUserId(), req, principal.getAgencyId()));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ROLE_ADMIN', 'ROLE_MASTER')")
    public ResponseEntity<UserResponse> createAgent(
            @Valid @RequestBody CreateUserRequest req,
            @AuthenticationPrincipal AgentPrincipal principal) {
        try {
            return ResponseEntity.status(201).body(userService.createAgent(req, principal.getAgencyId()));
        } catch (Exception e) {
            log.error("Error in createAgent for agencyId={}: {}", principal.getAgencyId(), e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @GetMapping("/setup/info")
    public ResponseEntity<Map<String, String>> getSetupInfo(@RequestParam String token) {
        return ResponseEntity.ok(userService.getSetupInfo(token));
    }

    @PostMapping("/setup")
    public ResponseEntity<Void> completeSetup(@Valid @RequestBody AgentSetupRequest req) {
        try {
            userService.completeSetup(req);
            return ResponseEntity.ok().build();
        } catch (Exception e) {
            log.error("Error in completeSetup: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @GetMapping("/agents")
    @PreAuthorize("hasAnyRole('ROLE_ADMIN', 'ROLE_AGENT')")
    public ResponseEntity<List<UserResponse>> getAgentsForDropdown(
            @AuthenticationPrincipal AgentPrincipal principal) {
        return ResponseEntity.ok(userService.getAgentsByAgency(principal.getAgencyId()));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ROLE_ADMIN', 'ROLE_MASTER') or #principal.userId == #id")
    public ResponseEntity<UserResponse> getAgent(
            @PathVariable Long id,
            @AuthenticationPrincipal AgentPrincipal principal) {
        return ResponseEntity.ok(userService.getAgent(id, principal.getAgencyId()));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ROLE_ADMIN', 'ROLE_MASTER')")
    public ResponseEntity<UserResponse> updateAgent(
            @PathVariable Long id,
            @Valid @RequestBody UpdateUserRequest req,
            @AuthenticationPrincipal AgentPrincipal principal) {
        return ResponseEntity.ok(userService.updateAgent(id, req, principal.getAgencyId()));
    }

    @PatchMapping("/{id}/profile")
    @PreAuthorize("hasAnyRole('ROLE_ADMIN', 'ROLE_MASTER')")
    public ResponseEntity<UserResponse> updateAgentProfile(
            @PathVariable Long id,
            @RequestBody UpdateAgentProfileRequest req,
            @AuthenticationPrincipal AgentPrincipal principal) {
        return ResponseEntity.ok(userService.updateAgentProfile(id, req, principal.getAgencyId()));
    }

    @PatchMapping("/{id}/deactivate")
    @PreAuthorize("hasAnyRole('ROLE_ADMIN', 'ROLE_MASTER')")
    public ResponseEntity<Void> deactivateAgent(
            @PathVariable Long id,
            @AuthenticationPrincipal AgentPrincipal principal) {
        userService.deactivateAgent(id, principal.getAgencyId());
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ROLE_ADMIN', 'ROLE_MASTER')")
    public ResponseEntity<Void> deleteAgent(
            @PathVariable Long id,
            @AuthenticationPrincipal AgentPrincipal principal) {
        userService.deleteAgent(id, principal.getAgencyId());
        return ResponseEntity.noContent().build();
    }
}