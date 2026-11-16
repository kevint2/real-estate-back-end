package com.realestate.DataObjects.User;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class UpdateAgentProfileRequest {
    private String publicTitle;
    private String specialty;
    private String bio;
    private Integer yearsExperience;
    private String languagesCsv;
    private String areasCsv;
    private String licenseNumber;
    private String linkedinUrl;
    private String instagramUrl;
    private String facebookUrl;
}
