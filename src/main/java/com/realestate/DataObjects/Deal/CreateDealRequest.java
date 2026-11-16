package com.realestate.DataObjects.Deal;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@Setter
public class CreateDealRequest {

    @NotNull
    private Long propertyId;

    @NotNull
    private Long clientId;

    @NotNull
    private Long userId;

    private String notes;

    private BigDecimal paidAmount;

    private LocalDate  nextPaymentDate;
}