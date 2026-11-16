package com.realestate.DataObjects.Dashboard;

import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class DashboardStatsDTO {
    private Long totalProperties;
    private Long activeProperties;
    private Long inactiveProperties;
    private Long activeClients;
    private Long totalDeals;

    public DashboardStatsDTO(Long totalProperties, Long activeProperties,
                             Long inactiveProperties, Long activeClients, Long openDeals) {
        this.totalProperties = totalProperties;
        this.activeProperties = activeProperties;
        this.inactiveProperties = inactiveProperties;
        this.activeClients = activeClients;
        this.totalDeals = openDeals;
    }


}