package com.realestate.websiteMethods.PublicWebsiteDto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class PropertyInquiryRequest {
    private Long propertyId;
    private Long agentId;
    private String firstName;
    private String lastName;
    private String email;
    private String phone;
    private String message;
}
