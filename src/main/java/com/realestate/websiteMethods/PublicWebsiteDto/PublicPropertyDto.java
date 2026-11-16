package com.realestate.websiteMethods.PublicWebsiteDto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
public class PublicPropertyDto {

    private Long id;
    private String title;
    private String type;
    private String transaction;
    private BigDecimal price;
    private BigDecimal priceALL;
    private String address;
    private String city;
    private String neighborhood;
    private Integer beds;
    private Integer baths;
    private Double area;
    private String floor;
    private Integer year;
    private String parking;
    private boolean featured;
    private List<String> photos;
    private List<Long> agentIds;
    private String description;
    private List<String> amenities;
    private Double lat;
    private Double lng;
    private String currency;
}
