package com.realestate.DataObjects.Dashboard;

import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class MonthlyDealsDTO {
    private String month;
    private Long count;

    public MonthlyDealsDTO(String month, Long count) {
        this.month = month;
        this.count = count;
    }
}