package com.realestate.websiteMethods.PublicWebsiteDto;

import lombok.Getter;
import lombok.Setter;

import java.util.List;
import java.util.Map;

@Getter
@Setter
public class PublicSiteDataResponse {
    private List<String> cities;
    private List<PropertyTypeCountDto> propertyTypes;
    private Map<String, List<String>> zonesByCity;
    private List<SiteStatDto> stats;
    private List<PublicPropertyDto> featuredProperties;
    private List<PublicAgentDto> topAgents;
}
