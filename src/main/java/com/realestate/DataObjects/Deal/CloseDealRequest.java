package com.realestate.DataObjects.Deal;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
public class CloseDealRequest {
    private LocalDate closingDate;
}