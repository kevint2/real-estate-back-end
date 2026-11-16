package com.realestate.Models;

import jakarta.persistence.*;
import lombok.Data;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Getter
@Setter
@NoArgsConstructor
@Table(name = "property")
@Entity
public class Property {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "title", nullable = false)
    private String title;

    @Column(name = "description")
    private String description;

    @Column(name = "price", nullable = false, precision = 14, scale = 2)
    private BigDecimal price;

    @Column(name = "address_line")
    private String addressLine;

    @Column(name = "latitude")
    private Double latitude;

    @Column(name = "longitude")
    private Double longitude;

    @Column(name = "bedrooms")
    private Integer bedrooms;

    @Column(name = "bathrooms")
    private Integer bathrooms;

    @Column(name = "parking_spaces")
    private Integer parkingSpaces;

    @Column(name = "area_sqm")
    private Double areaSqm;

    @Column(name = "plot_sqm")
    private Double plotSqm;

    @Column(name = "year_built")
    private Integer yearBuilt;

    @Column(name = "floor")
    private Integer floor;

    @Column(name = "total_floors")
    private Integer totalFloors;

    @Column(name = "listing_type", nullable = false)
    @Enumerated(EnumType.STRING)
    private ListingType listingType;

    @Column(name = "promotion")
    private Boolean promotion = false;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "agency_id", nullable = false)
    private Agency agency;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "prop_type_id", nullable = false)
    private PropertyType propType;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "zone_id", nullable = false)
    private Zone zone;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "currency_id", nullable = false)
    private Currency currency;

    @OneToMany(mappedBy = "property", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<PropertyPhoto> photos = new ArrayList<>();

    @OneToMany(mappedBy = "property", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<PropertyLog> logs = new ArrayList<>();

    @OneToMany(mappedBy = "property", fetch = FetchType.LAZY)
    private List<Deal> deals = new ArrayList<>();

    @OneToMany(mappedBy = "property", fetch = FetchType.LAZY)
    private Set<UserProperty> assignments = new HashSet<>();

    @OneToMany(mappedBy = "property", fetch = FetchType.LAZY)
    private List<Client> clients = new ArrayList<>();

    public enum ListingType {
        SALE,
        RENT,
        SOLD,
        RENTED
    }
}
