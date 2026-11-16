package com.realestate.DataObjects.Report;

import lombok.Builder;
import lombok.Getter;
import java.math.BigDecimal;
import java.util.List;

@Getter
@Builder
public class FinancialReportDTO {
    private long totalDeals;
    private BigDecimal totalValue;
    private BigDecimal totalPaidValue;
    private BigDecimal averageDealValue;
    private long saleDeals;
    private long rentDeals;
    private BigDecimal saleValue;
    private BigDecimal rentValue;
    private long cancelledDeals;
    private BigDecimal cancelledValue;
    private List<AgentReportDTO> byAgent;
    private List<MonthlyRevenueDTO> byMonth;
}