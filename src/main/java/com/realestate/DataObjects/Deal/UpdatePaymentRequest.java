package com.realestate.DataObjects.Deal;

import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@Setter
public class UpdatePaymentRequest {
    private BigDecimal paidAmount;
    private LocalDate nextPaymentDate;
}