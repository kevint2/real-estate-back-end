package com.realestate.Controllers;
import com.realestate.DataObjects.Dashboard.DashboardStatsDTO;
import com.realestate.DataObjects.Dashboard.AgentPerformanceDTO;
import com.realestate.DataObjects.Dashboard.MonthlyDealsDTO;
import com.realestate.Security.AgentPrincipal;
import com.realestate.Services.DashboardService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final DashboardService dashboardService;

    @GetMapping("/stats")
    public ResponseEntity<DashboardStatsDTO> getStats(
            @AuthenticationPrincipal AgentPrincipal principal) {
        return ResponseEntity.ok(dashboardService.getStats(
                principal.getAgencyId(), principal.getUserId(), principal.getRole()));
    }

    @GetMapping("/agents")
    public ResponseEntity<List<AgentPerformanceDTO>> getAgentPerformance(
            @AuthenticationPrincipal AgentPrincipal principal) {
        return ResponseEntity.ok(dashboardService.getAgentPerformance(
                principal.getAgencyId(), principal.getUserId(), principal.getRole()));
    }

    @GetMapping("/deals/monthly")
    public ResponseEntity<List<MonthlyDealsDTO>> getMonthlyDeals(
            @AuthenticationPrincipal AgentPrincipal principal) {
        return ResponseEntity.ok(dashboardService.getMonthlyDeals(principal.getAgencyId(), principal.getUserId(), principal.getRole()));
    }
}
