package com.realestate.websiteMethods.PublicWebsiteDto;

import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
public class PublicAgentDto {
    private Long id;
    private String name;
    private String title;
    private String specialty;
    private String city;
    private List<String> cityList;
    private String photo;
    private String bio;
    private String licenseNumber;
    private String linkedinUrl;
    private String instagramUrl;
    private String facebookUrl;
    private List<String> languages;
    private List<String> areas;
    private Long listings;
    private Long sold;
    private Integer experience;
    private Integer cities;
    private String email;
    private String phone;

}
