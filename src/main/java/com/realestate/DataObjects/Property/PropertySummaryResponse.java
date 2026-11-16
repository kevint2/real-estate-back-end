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
public class PropertySummaryResponse {
    private Long id;
    private String title;
    private String propType;
    private ListingType listingType;
    private BigDecimal price;
    private String currency;
    private String city;
    private String zone;
    private Double areaSqm;
    private List<String> photoPaths = new ArrayList<>();
    private List<String> agentNames = new ArrayList<>();

    public PropertySummaryResponse(Long id, String title, String propType, ListingType listingType,
                                   BigDecimal price, String currency, String city, String zone,
                                   Double areaSqm) {
        this.id = id;
        this.title = title;
        this.propType = propType;
        this.listingType = listingType;
        this.price = price;
        this.currency = currency;
        this.city = city;
        this.zone = zone;
        this.areaSqm = areaSqm;
    }
}
