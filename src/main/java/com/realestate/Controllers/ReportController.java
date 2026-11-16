package com.realestate.Controllers;

import com.realestate.DataObjects.Report.FinancialReportDTO;
import com.realestate.Security.AgentPrincipal;
import com.realestate.Services.ReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

@RestController
@RequestMapping("/api/reports")
@RequiredArgsConstructor
public class ReportController {

    private final ReportService reportService;

    @GetMapping("/financial")
    @PreAuthorize("hasAnyRole('ROLE_ADMIN', 'ROLE_AGENT')")
    public ResponseEntity<FinancialReportDTO> financial(
            @AuthenticationPrincipal AgentPrincipal principal,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to,
            @RequestParam(required = false) Long agentId,
            @RequestParam(required = false) String propertyType) {

        return ResponseEntity.ok(resolveReport(principal, from, to, agentId, propertyType));
    }

    @GetMapping("/financial/export/csv")
    @PreAuthorize("hasAnyRole('ROLE_ADMIN', 'ROLE_AGENT')")
    public ResponseEntity<byte[]> exportCsv(
            @AuthenticationPrincipal AgentPrincipal principal,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to,
            @RequestParam(required = false) Long agentId,
            @RequestParam(required = false) String propertyType) {

        byte[] csv = reportService.exportCsv(resolveReport(principal, from, to, agentId, propertyType), propertyType);

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"financial-report.csv\"")
                .contentType(MediaType.parseMediaType("text/csv"))
                .body(csv);
    }

    @GetMapping("/financial/export/pdf")
    @PreAuthorize("hasAnyRole('ROLE_ADMIN', 'ROLE_AGENT')")
    public ResponseEntity<byte[]> exportPdf(
            @AuthenticationPrincipal AgentPrincipal principal,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to,
            @RequestParam(required = false) Long agentId,
            @RequestParam(required = false) String propertyType) {

        byte[] pdf = reportService.exportPdf(resolveReport(principal, from, to, agentId, propertyType), propertyType);

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"financial-report.pdf\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }

    private FinancialReportDTO resolveReport(AgentPrincipal principal,
                                             LocalDateTime from,
                                             LocalDateTime to,
                                             Long agentId,
                                             String propertyType) {
        LocalDate fromDate = from != null ? from.toLocalDate() : null;
        LocalDate toDate = to != null ? to.toLocalDate() : null;
        Long effectiveAgentId = "ROLE_AGENT".equals(principal.getRole())
                ? principal.getUserId() : agentId;
        return reportService.generate(principal.getAgencyId(), fromDate, toDate, effectiveAgentId, propertyType);
    }
}