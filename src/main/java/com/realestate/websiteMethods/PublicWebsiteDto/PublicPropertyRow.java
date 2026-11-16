package com.realestate.websiteMethods.PublicWebsiteDto;

import com.realestate.Models.Property;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.math.BigDecimal;

@Data
@AllArgsConstructor
public class PublicPropertyRow {

    private Long id;
    private String title;
    private String propTypeName;
    private Property.ListingType listingType;
    private BigDecimal price;
    private String currencyCode;
    private String currencySymbol;
    private String addressLine;
    private String cityName;
    private String zoneName;
    private Integer beds;
    private Integer baths;
    private Double areaSqm;
    private Integer floor;
    private Integer totalFloors;
    private Integer yearBuilt;
    private Integer parkingSpaces;
    private Boolean promotion;
    private Double latitude;
    private Double longitude;
    private String description;
    private Long agentId;
    private String photoFileName;
    private Integer imagePosition;
    // 21-param constructor â€” no agentId / photo fields (used by flat list queries)
    public PublicPropertyRow(
            Long id, String title, String propTypeName, Property.ListingType listingType,
            BigDecimal price, String currencyCode, String currencySymbol,
            String addressLine, String cityName, String zoneName,
            Integer beds, Integer baths, Double areaSqm,
            Integer floor, Integer totalFloors, Integer yearBuilt,
            Integer parkingSpaces, Boolean promotion,
            Double latitude, Double longitude, String description) {
        this(id, title, propTypeName, listingType, price, currencyCode, currencySymbol,
                addressLine, cityName, zoneName, beds, baths, areaSqm,
                floor, totalFloors, yearBuilt, parkingSpaces, promotion,
                latitude, longitude, description, null, null, null);
    }
    // 23-param constructor â€” photo fields included, agentId null (used by detail query)
    public PublicPropertyRow(
            Long id, String title, String propTypeName, Property.ListingType listingType,
            BigDecimal price, String currencyCode, String currencySymbol,
            String addressLine, String cityName, String zoneName,
            Integer beds, Integer baths, Double areaSqm,
            Integer floor, Integer totalFloors, Integer yearBuilt,
            Integer parkingSpaces, Boolean promotion,
            Double latitude, Double longitude, String description,
            String photoFileName, Integer imagePosition) {
        this(id, title, propTypeName, listingType, price, currencyCode, currencySymbol,
                addressLine, cityName, zoneName, beds, baths, areaSqm,
                floor, totalFloors, yearBuilt, parkingSpaces, promotion,
                latitude, longitude, description, null, photoFileName, imagePosition);
    }
}
