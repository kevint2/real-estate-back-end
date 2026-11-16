package com.realestate.DataObjects.Property;

import com.realestate.Models.Property.ListingType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Setter
public class CreatePropertyRequest {

    @NotBlank
    private String title;

    private String description;

    @NotNull
    private BigDecimal price;

    @NotNull
    private ListingType listingType;

    @NotNull
    private Long propTypeId;

    @NotNull
    private Long zoneId;

    @NotNull
    private Long currencyId;

    private List<Long> agentIds;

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
    private boolean promotion = false;

    private List<String> photoFileNames;
}
