package com.realestate.Repositories;

import com.realestate.DataObjects.Property.PropertyInquiryProjection;
import com.realestate.DataObjects.Property.PropertySummaryResponse;
import com.realestate.websiteMethods.PublicWebsiteDto.PublicPropertyRow;
import com.realestate.Models.Property;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PropertyRepository extends JpaRepository<Property, Long> {


    @Query(value = "SELECT COUNT(*) FROM property WHERE listing_type IN :listingTypes AND agency_id = :agencyId", nativeQuery = true)
    long countByListingTypeInAndAgencyId(@Param("listingTypes") List<String> listingTypes, @Param("agencyId") Long agencyId);

    @Query(value = "SELECT COUNT(*) FROM property WHERE listing_type NOT IN :listingTypes AND agency_id = :agencyId", nativeQuery = true)
    long countByListingTypeNotInAndAgencyId(@Param("listingTypes") List<String> listingTypes, @Param("agencyId") Long agencyId);

    @Query(value = "SELECT COUNT(*) FROM property p WHERE p.listing_type IN :listingTypes AND p.agency_id = :agencyId AND EXISTS (SELECT 1 FROM user_property up WHERE up.property_id = p.id AND up.user_id = :agentId)", nativeQuery = true)
    long countByListingTypeInAndAgencyIdAndAgentId(@Param("listingTypes") List<String> listingTypes, @Param("agencyId") Long agencyId, @Param("agentId") Long agentId);

    @Query(value = "SELECT COUNT(*) FROM property p WHERE p.listing_type NOT IN :listingTypes AND p.agency_id = :agencyId AND EXISTS (SELECT 1 FROM user_property up WHERE up.property_id = p.id AND up.user_id = :agentId)", nativeQuery = true)
    long countByListingTypeNotInAndAgencyIdAndAgentId(@Param("listingTypes") List<String> listingTypes, @Param("agencyId") Long agencyId, @Param("agentId") Long agentId);

    @Query(value = "SELECT EXISTS(SELECT 1 FROM user_property up WHERE up.property_id = :id AND up.user_id = :agentId)", nativeQuery = true)
    boolean existsByIdAndAgentId(@Param("id") Long id, @Param("agentId") Long agentId);


    @Query("""
                SELECT new com.realestate.websiteMethods.PublicWebsiteDto.PublicPropertyRow(
                    p.id, p.title, p.propType.name, p.listingType, p.price,
                    p.currency.code, p.currency.symbol,
                    p.addressLine, p.zone.city.name, p.zone.name,
                    p.bedrooms, p.bathrooms, p.areaSqm,
                    p.floor, p.totalFloors, p.yearBuilt,
                    p.parkingSpaces, p.promotion,
                    p.latitude, p.longitude, p.description
                )
                FROM Property p
                WHERE p.agency.id = :agencyId
                  AND p.listingType <> com.realestate.Models.Property.ListingType.SOLD
                  AND p.listingType <> com.realestate.Models.Property.ListingType.RENTED
            """)
    List<PublicPropertyRow> findPublishedWithDetailsByAgencyId(@Param("agencyId") Long agencyId);

    @Query("""
            
                SELECT new com.realestate.websiteMethods.PublicWebsiteDto.PublicPropertyRow(
                    p.id, p.title, p.propType.name, p.listingType, p.price,
                    p.currency.code, p.currency.symbol,
                    p.addressLine, p.zone.city.name, p.zone.name,
                    p.bedrooms, p.bathrooms, p.areaSqm,
                    p.floor, p.totalFloors, p.yearBuilt,
                    p.parkingSpaces, p.promotion,
                    p.latitude, p.longitude, p.description
                )
                FROM Property p
                WHERE p.agency.id = :agencyId
                  AND p.promotion = true
                  AND p.listingType <> com.realestate.Models.Property.ListingType.SOLD
                  AND p.listingType <> com.realestate.Models.Property.ListingType.RENTED
            """)
    List<PublicPropertyRow> findFeaturedByAgencyId(@Param("agencyId") Long agencyId);

    @Query("""
                SELECT new com.realestate.websiteMethods.PublicWebsiteDto.PublicPropertyRow(
                    p.id, p.title, p.propType.name, p.listingType, p.price,
                    p.currency.code, p.currency.symbol,
                    p.addressLine, p.zone.city.name, p.zone.name,
                    p.bedrooms, p.bathrooms, p.areaSqm,
                    p.floor, p.totalFloors, p.yearBuilt,
                    p.parkingSpaces, p.promotion,
                    p.latitude, p.longitude, p.description
                )
                FROM Property p
                join p.assignments up
                WHERE p.agency.id = :agencyId
                  AND p.listingType <> com.realestate.Models.Property.ListingType.SOLD
                  AND p.listingType <> com.realestate.Models.Property.ListingType.RENTED
                  AND up.user.id = :agentId
            """)
    List<PublicPropertyRow> findPublishedByAgencyIdAndAgentId(
            @Param("agencyId") Long agencyId,
            @Param("agentId") Long agentId);

    @Query("""
                SELECT new com.realestate.websiteMethods.PublicWebsiteDto.PublicPropertyRow(
                    p.id, p.title, p.propType.name, p.listingType, p.price,
                    p.currency.code, p.currency.symbol,
                    p.addressLine, p.zone.city.name, p.zone.name,
                    p.bedrooms, p.bathrooms, p.areaSqm,
                    p.floor, p.totalFloors, p.yearBuilt,
                    p.parkingSpaces, p.promotion,
                    p.latitude, p.longitude, p.description,
                    ph.fileName, ph.imagePosition
                )
                FROM Property p
                LEFT JOIN p.photos ph
                WHERE p.id = :id
                  AND p.agency.id = :agencyId
                  AND p.listingType <> com.realestate.Models.Property.ListingType.SOLD
                  AND p.listingType <> com.realestate.Models.Property.ListingType.RENTED
                ORDER BY ph.imagePosition
            """)
    List<PublicPropertyRow> findPublicDetailByIdAndAgencyId(
            @Param("id") Long id,
            @Param("agencyId") Long agencyId);

    @Query("""
                SELECT up.user.id, up.user.firstName, up.user.lastName
                FROM UserProperty up
                WHERE up.property.id = :propertyId
            """)
    List<Object[]> findAgentsByPropertyId(@Param("propertyId") Long propertyId);

    @Query("""
                SELECT new com.realestate.DataObjects.Property.PropertyInquiryProjection(
                    p.id, p.title,
                    up.user.id, up.user.email
                )
                FROM Property p
                LEFT JOIN p.assignments up
                WHERE p.id = :id
                  AND p.agency.id = :agencyId
                  AND p.listingType <> com.realestate.Models.Property.ListingType.SOLD
            """)
    List<PropertyInquiryProjection> findInquiryProjectionByIdAndAgencyId(
            @Param("id") Long id,
            @Param("agencyId") Long agencyId
    );

    @Query("""
                SELECT p.id, p.title
                FROM Property p
                WHERE p.agency.id = :agencyId
                  AND p.listingType NOT IN (
                        com.realestate.Models.Property.ListingType.SOLD,
                        com.realestate.Models.Property.ListingType.RENTED
                  )
                ORDER BY p.id DESC
            """)
    List<Object[]> findAvailablePropertyIdTitlesByAgencyId(@Param("agencyId") Long agencyId);

    @Query("""
                SELECT DISTINCT p.zone.city.name, p.zone.name
                FROM Property p
                WHERE p.agency.id = :agencyId
                  AND p.listingType NOT IN (
                        com.realestate.Models.Property.ListingType.SOLD,
                        com.realestate.Models.Property.ListingType.RENTED
                  )
            """)
    List<Object[]> findCityZonePairsByAgencyId(@Param("agencyId") Long agencyId);

    @Query("""
                SELECT p.propType.name, COUNT(p)
                FROM Property p
                WHERE p.agency.id = :agencyId
                  AND p.listingType NOT IN (
                        com.realestate.Models.Property.ListingType.SOLD,
                        com.realestate.Models.Property.ListingType.RENTED
                  )
                GROUP BY p.propType.name
                ORDER BY p.propType.name
            """)
    List<Object[]> countByPropertyTypeAndAgencyId(@Param("agencyId") Long agencyId);

    @Query("""
                SELECT p.id, p.title, up.user.id, up.user.firstName, up.user.lastName
                FROM Property p
                LEFT JOIN p.assignments up
                WHERE p.agency.id = :agencyId
                  AND p.listingType NOT IN (
                        com.realestate.Models.Property.ListingType.SOLD,
                        com.realestate.Models.Property.ListingType.RENTED
                  )
                ORDER BY p.id DESC
            """)
    List<Object[]> findAvailableForClientAssignment(
            @Param("agencyId") Long agencyId);

    @Query("""
                SELECT p.id, p.title, up.user.id, up.user.firstName, up.user.lastName
                FROM Property p
                JOIN p.assignments up
                WHERE p.agency.id = :agencyId
                  AND up.user.id = :agentId
                  AND p.listingType NOT IN (
                        com.realestate.Models.Property.ListingType.SOLD,
                        com.realestate.Models.Property.ListingType.RENTED
                  )
                ORDER BY p.id DESC
            """)
    List<Object[]> findAvailableForClientAssignmentByAgent(
            @Param("agencyId") Long agencyId,
            @Param("agentId") Long agentId);


    @Query("""
                SELECT COUNT(DISTINCT p) FROM Property p
                JOIN p.assignments up
                WHERE p.agency.id = :agencyId
                  AND p.listingType = com.realestate.Models.Property.ListingType.SOLD
                  AND up.user.id = :agentId
            """)
    long countSoldByAgentAndAgency(
            @Param("agentId") Long agentId,
            @Param("agencyId") Long agencyId
    );

    @Query("""
                SELECT up.user.id, COUNT(DISTINCT p)
                FROM Property p
                JOIN p.assignments up
                WHERE p.agency.id = :agencyId
                  AND p.listingType = com.realestate.Models.Property.ListingType.SOLD
                  AND up.user.id IN :agentIds
                GROUP BY up.user.id
            """)
    List<Object[]> countSoldByAgentIds(
            @Param("agencyId") Long agencyId,
            @Param("agentIds") List<Long> agentIds
    );

    @Query("""
                SELECT DISTINCT p
                FROM Property p
                JOIN FETCH p.propType
                JOIN FETCH p.zone z
                JOIN FETCH z.city
                JOIN FETCH p.currency
                JOIN FETCH p.agency
                LEFT JOIN FETCH p.photos
                LEFT JOIN FETCH p.assignments up
                LEFT JOIN FETCH up.user
                WHERE p.id = :id
            """)
    Optional<Property> findByIdWithDetails(@Param("id") Long id);

    @Query("""
                SELECT new com.realestate.DataObjects.Property.PropertySummaryResponse(
                    p.id, p.title, p.propType.name, p.listingType, p.price, p.currency.code,
                    p.zone.city.name, p.zone.name, p.areaSqm
                )
                FROM Property p
                WHERE p.agency.id = :agencyId
            """)
    List<PropertySummaryResponse> findSummaryByAgencyId(@Param("agencyId") Long agencyId);

    @Query("""
                SELECT DISTINCT new com.realestate.DataObjects.Property.PropertySummaryResponse(
                    p.id, p.title, p.propType.name, p.listingType, p.price, p.currency.code,
                    p.zone.city.name, p.zone.name, p.areaSqm
                )
                FROM Property p
                JOIN p.assignments up
                WHERE p.agency.id = :agencyId
                  AND up.user.id = :agentId
            """)
    List<PropertySummaryResponse> findSummaryByAgencyIdAndAgentId(
            @Param("agencyId") Long agencyId,
            @Param("agentId") Long agentId);
}
