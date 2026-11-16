package com.realestate.Controllers;

import com.realestate.DataObjects.Meeting.MeetingRequest;
import com.realestate.DataObjects.Meeting.MeetingResponse;
import com.realestate.Security.AgentPrincipal;
import com.realestate.Services.MeetingService;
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
@RequestMapping("/api/meetings")
@RequiredArgsConstructor
public class MeetingController {

    private final MeetingService meetingService;

    @PostMapping
    @PreAuthorize("hasAnyRole('ROLE_ADMIN', 'ROLE_AGENT')")
    public ResponseEntity<MeetingResponse> create(
            @RequestBody MeetingRequest request,
            @AuthenticationPrincipal AgentPrincipal principal) {
        try {
            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(meetingService.create(request, principal.getAgencyId(),
                            principal.getUserId(), principal.getRole()));
        } catch (Exception e) {
            log.error("Error in create meeting for agencyId={}: {}", principal.getAgencyId(), e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ROLE_ADMIN', 'ROLE_AGENT')")
    public ResponseEntity<List<MeetingResponse>> getAll(
            @AuthenticationPrincipal AgentPrincipal principal) {
        return ResponseEntity.ok(meetingService.getAll(
                principal.getAgencyId(), principal.getUserId(), principal.getRole()));
    }

    @GetMapping("/today")
    @PreAuthorize("hasAnyRole('ROLE_ADMIN', 'ROLE_AGENT')")
    public ResponseEntity<List<MeetingResponse>> getToday(
            @AuthenticationPrincipal AgentPrincipal principal) {
        return ResponseEntity.ok(meetingService.getToday(
                principal.getAgencyId(), principal.getUserId(), principal.getRole()));
    }

    @GetMapping("/month")
    @PreAuthorize("hasAnyRole('ROLE_ADMIN', 'ROLE_AGENT')")
    public ResponseEntity<List<MeetingResponse>> getMonth(
            @AuthenticationPrincipal AgentPrincipal principal) {
        return ResponseEntity.ok(meetingService.getMonth(
                principal.getAgencyId(), principal.getUserId(), principal.getRole()));
    }

    @GetMapping("/upcoming")
    @PreAuthorize("hasAnyRole('ROLE_ADMIN', 'ROLE_AGENT')")
    public ResponseEntity<List<MeetingResponse>> getUpcoming(
            @AuthenticationPrincipal AgentPrincipal principal) {
        return ResponseEntity.ok(meetingService.getUpcoming(
                principal.getAgencyId(), principal.getUserId(), principal.getRole()));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ROLE_ADMIN', 'ROLE_AGENT')")
    public ResponseEntity<Void> delete(
            @PathVariable Long id,
            @AuthenticationPrincipal AgentPrincipal principal) {
        meetingService.delete(id, principal.getAgencyId());
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('ROLE_ADMIN', 'ROLE_AGENT')")
    public ResponseEntity<MeetingResponse> updateStatus(
            @PathVariable Long id,
            @RequestBody Map<String, String> body,
            @AuthenticationPrincipal AgentPrincipal principal) {
        return ResponseEntity.ok(meetingService.updateStatus(
                id, body.get("status"), body.get("notes"), principal.getAgencyId()));
    }
}