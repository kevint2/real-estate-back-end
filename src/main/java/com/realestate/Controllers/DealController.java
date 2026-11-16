package com.realestate.Controllers;

import com.realestate.DataObjects.Deal.CreateDealRequest;
import com.realestate.DataObjects.Deal.DealResponse;
import com.realestate.DataObjects.Deal.UpdatePaymentRequest;
import com.realestate.Security.AgentPrincipal;
import com.realestate.Services.DealService;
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
@RequestMapping("/api/deals")
@RequiredArgsConstructor
public class DealController {

    private final DealService dealService;

    @GetMapping
    @PreAuthorize("hasAnyRole('ROLE_ADMIN', 'ROLE_AGENT')")
    public ResponseEntity<List<DealResponse>> getAll(
            @AuthenticationPrincipal AgentPrincipal principal) {
        return ResponseEntity.ok(dealService.getAllByAgency(
                principal.getAgencyId(),
                principal.getUserId(),
                principal.getRole()
        ));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ROLE_ADMIN', 'ROLE_AGENT')")
    public ResponseEntity<DealResponse> getById(
            @PathVariable Long id,
            @AuthenticationPrincipal AgentPrincipal principal) {
        return ResponseEntity.ok(dealService.getById(id, principal.getAgencyId()));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ROLE_ADMIN', 'ROLE_AGENT')")
    public ResponseEntity<DealResponse> create(
            @Valid @RequestBody CreateDealRequest req,
            @AuthenticationPrincipal AgentPrincipal principal) {
        try {
            return ResponseEntity.status(201).body(dealService.create(req, principal.getAgencyId()));
        } catch (Exception e) {
            log.error("Error in create deal: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @PostMapping("/{id}/cancel-request")
    @PreAuthorize("hasRole('ROLE_AGENT')")
    public ResponseEntity<DealResponse> requestCancellation(
            @PathVariable Long id,
            @RequestBody Map<String, String> body,
            @AuthenticationPrincipal AgentPrincipal principal) {
        try {
            return ResponseEntity.ok(dealService.requestCancellation(id, body.get("note"), principal.getAgencyId()));
        } catch (Exception e) {
            log.error("Error in requestCancellation for dealId={}: {}", id, e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @PostMapping("/{id}/cancel-resolve")
    @PreAuthorize("hasRole('ROLE_ADMIN')")
    public ResponseEntity<DealResponse> resolveCancellation(
            @PathVariable Long id,
            @RequestBody Map<String, String> body,
            @AuthenticationPrincipal AgentPrincipal principal) {
        try {
            return ResponseEntity.ok(dealService.resolveCancellation(
                    id, body.get("note"), body.get("action"), principal.getAgencyId()));
        } catch (Exception e) {
            log.error("Error in resolveCancellation for dealId={}: {}", id, e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('ROLE_ADMIN')")
    public ResponseEntity<DealResponse> toggleStatus(
            @PathVariable Long id,
            @AuthenticationPrincipal AgentPrincipal principal) {
        return ResponseEntity.ok(dealService.toggleStatus(id, principal.getAgencyId()));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ROLE_ADMIN')")
    public ResponseEntity<Void> delete(
            @PathVariable Long id,
            @AuthenticationPrincipal AgentPrincipal principal) {
        dealService.delete(id, principal.getAgencyId());
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/payment")
    @PreAuthorize("hasAnyRole('ROLE_ADMIN', 'ROLE_AGENT')")
    public ResponseEntity<DealResponse> updatePayment(
            @PathVariable Long id,
            @RequestBody UpdatePaymentRequest req,
            @AuthenticationPrincipal AgentPrincipal principal) {
        return ResponseEntity.ok(dealService.updatePayment(id, req.getPaidAmount(), req.getNextPaymentDate(), principal.getAgencyId(), principal.getUserId(), principal.getRole()));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> handleIllegalArgument(IllegalArgumentException ex) {
        return ResponseEntity.badRequest().body(Map.of("message", ex.getMessage()));
    }


    @GetMapping("/pending-count")
    @PreAuthorize("hasRole('ROLE_ADMIN')")
    public ResponseEntity<Long> pendingCount(@AuthenticationPrincipal AgentPrincipal principal) {
        return ResponseEntity.ok(dealService.countPendingCancellations(principal.getAgencyId()));
    }

    @GetMapping("/resolved-count")
    @PreAuthorize("hasRole('ROLE_AGENT')")
    public ResponseEntity<Long> resolvedCount(@AuthenticationPrincipal AgentPrincipal principal) {
        return ResponseEntity.ok(dealService.countResolvedForAgent(principal.getAgencyId(), principal.getUserId()));
    }

    @PostMapping("/{id}/acknowledge")
    @PreAuthorize("hasRole('ROLE_AGENT')")
    public ResponseEntity<Void> acknowledge(
            @PathVariable Long id,
            @AuthenticationPrincipal AgentPrincipal principal) {
        try {
            dealService.acknowledgeDealResolution(id, principal.getAgencyId());
            return ResponseEntity.ok().build();
        } catch (Exception e) {
            log.error("Error in acknowledge for dealId={}: {}", id, e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

}