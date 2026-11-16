package com.realestate.DataObjects.Dashboard;

import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class AgentPerformanceDTO {
    private String firstName;
    private String lastName;
    private Long activeProperties;
    private Long totalDeals;

    public AgentPerformanceDTO(String firstName, String lastName,
                               Long activeProperties, Long totalDeals) {
        this.firstName = firstName;
        this.lastName = lastName;
        this.activeProperties = activeProperties;
        this.totalDeals = totalDeals;
    }
    public AgentPerformanceDTO(String firstName, String lastName,
                               Integer activeProperties, Integer totalDeals) {
        this.firstName = firstName;
        this.lastName = lastName;
        this.activeProperties = activeProperties == null ? 0L : activeProperties.longValue();
        this.totalDeals = totalDeals == null ? 0L : totalDeals.longValue();
    }

}