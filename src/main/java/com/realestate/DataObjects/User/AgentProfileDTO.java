package com.realestate.DataObjects.User;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class AgentProfileDTO {
    private Long id;
    private String photoUrl;
    private String publicTitle;
    private SpecialtyDto specialty;
    private String bio;
    private Integer yearsExperience;
    private String languagesCsv;
    private String areasCsv;
    private String licenseNumber;
    private String linkedinUrl;
    private String instagramUrl;
    private String facebookUrl;
}
