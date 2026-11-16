package com.realestate.DataObjects.Property;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class PropertyInquiryProjection {
    private Long id;
    private String title;
    private Long agentId;
    private String agentEmail;
}
