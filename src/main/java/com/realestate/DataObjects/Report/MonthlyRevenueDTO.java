package com.realestate.DataObjects.Report;

import lombok.AllArgsConstructor;
import lombok.Getter;
import java.math.BigDecimal;

@Getter
@AllArgsConstructor
public class MonthlyRevenueDTO {
    private String month;
    private long dealCount;
    private BigDecimal totalValue;
}