package com.realestate.DataObjects.Property;

import com.realestate.Models.Property.ListingType;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
public class PropertyResponse {

    private Long id;
    private String title;
    private String description;
    private BigDecimal price;
    private ListingType listingType;
    private Long propTypeId;
    private String propType;
    private Long cityId;
    private String city;
    private Long zoneId;
    private String zone;
    private Long currencyId;
    private String currency;
    private List<Long> agentIds = new ArrayList<>();
    private List<String> agentNames = new ArrayList<>();
    private String addressLine;
    private Double latitude;
    private Double longitude;
    private Integer bedrooms;
    private Integer bathrooms;
    private Integer parkingSpaces;
    private Double areaSqm;
    private Double plotSqm;
    private Integer yearBuilt;
    private Integer floor;
    private Integer totalFloors;
    private boolean promotion;
    private Long agencyId;
    private List<String> photoPaths;
    private List<PhotoDto> photos;
}
