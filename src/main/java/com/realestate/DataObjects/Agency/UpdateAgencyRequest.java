package com.realestate.DataObjects.Agency;

import lombok.Getter;

@Getter
public class UpdateAgencyRequest {
    private String agencyName;
    private String agencyEmail;
    private String agencyPhone;
    private String agencyNipt;
    private String agencyAddress;
}