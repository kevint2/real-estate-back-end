package com.realestate.DataObjects.Report;

import lombok.Builder;
import lombok.Getter;
import java.math.BigDecimal;

@Getter
@Builder
public class AgentReportDTO {
    private Long agentId;
    private String clientName;
    private String agentName;
    private long dealCount;
    private BigDecimal totalValue;
}