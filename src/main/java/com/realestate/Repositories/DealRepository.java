package com.realestate.Repositories;

import com.realestate.DataObjects.Deal.DealResponse;
import com.realestate.Models.Deal;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface DealRepository extends JpaRepository<Deal, Long> {

    boolean existsByClientId(Long clientId);

    @Query("""
                SELECT COUNT(d) > 0 FROM Deal d
                WHERE d.property.id = :propertyId
                AND d.status = com.realestate.Models.Deal.DealStatus.ACTIVE
                AND d.id != :excludeDealId
            """)
    boolean existsActiveDealForProperty(@Param("propertyId") Long propertyId,
                                        @Param("excludeDealId") Long excludeDealId);


    @Query("SELECT FUNCTION('date_part', 'year', d.createdAt), " +
            "FUNCTION('date_part', 'month', d.createdAt), " +
            "COUNT(d) " +
            "FROM Deal d " +
            "WHERE d.property.agency.id = :agencyId " +
            "AND d.createdAt >= :startDate " +
            "GROUP BY FUNCTION('date_part', 'year', d.createdAt), " +
            "FUNCTION('date_part', 'month', d.createdAt) " +
            "ORDER BY FUNCTION('date_part', 'year', d.createdAt), " +
            "FUNCTION('date_part', 'month', d.createdAt)")
    List<Object[]> findMonthlyDealsByAgency(@Param("agencyId") Long agencyId,
                                            @Param("startDate") LocalDate startDate);

    @Query("SELECT FUNCTION('date_part', 'year', d.createdAt), " +
            "FUNCTION('date_part', 'month', d.createdAt), " +
            "COUNT(d) " +
            "FROM Deal d " +
            "WHERE d.property.agency.id = :agencyId " +
            "AND d.client.agent.id = :agentId " +
            "AND d.createdAt >= :startDate " +
            "GROUP BY FUNCTION('date_part', 'year', d.createdAt), " +
            "FUNCTION('date_part', 'month', d.createdAt) " +
            "ORDER BY FUNCTION('date_part', 'year', d.createdAt), " +
            "FUNCTION('date_part', 'month', d.createdAt)")
    List<Object[]> findMonthlyDealsByAgencyAndAgent(@Param("agencyId") Long agencyId,
                                                    @Param("agentId") Long agentId,
                                                    @Param("startDate") LocalDate startDate);

    @Query("""
    SELECT new com.realestate.DataObjects.Deal.DealResponse(
        d.id, d.source,
        d.property.price, d.property.currency.code,
        d.notes, d.createdAt,
        d.client.id, CONCAT(d.client.firstName, ' ', d.client.lastName),
        d.property.id, d.property.title,
        d.client.agent.id,
        CONCAT(d.client.agent.firstName, ' ', d.client.agent.lastName),
        CASE d.property.listingType
            WHEN com.realestate.Models.Property.ListingType.SOLD    THEN 'SOLD'
            WHEN com.realestate.Models.Property.ListingType.RENTED  THEN 'RENTED'
            WHEN com.realestate.Models.Property.ListingType.SALE    THEN 'SALE'
            WHEN com.realestate.Models.Property.ListingType.RENT    THEN 'RENT'
            ELSE 'UNKNOWN' END,
        d.paidAmount,
        d.nextPaymentDate,
        CAST(d.status as string),
        d.cancelAgentNote,
        d.cancelAdminNote,
        CAST(d.cancelRequestedAt as string),
        d.agentSeenResolution
    )
    FROM Deal d
    WHERE d.property.agency.id = :agencyId
    ORDER BY d.createdAt DESC
""")
    List<DealResponse> findAllByAgency(@Param("agencyId") Long agencyId);

    @Query("""
                SELECT COUNT(d) FROM Deal d
                WHERE d.property.agency.id = :agencyId
            """)
    long countDealsByAgency(@Param("agencyId") Long agencyId);

    @Query("""
                SELECT d FROM Deal d
                JOIN FETCH d.property p
                JOIN FETCH d.client c
                LEFT JOIN FETCH c.agent
                WHERE p.agency.id = :agencyId
                AND d.createdAt >= :from
                AND d.createdAt <= :to
                ORDER BY d.createdAt DESC
            """)
    List<Deal> findByAgencyAndDateRange(
            @Param("agencyId") Long agencyId,
            @Param("from") LocalDate from,
            @Param("to") LocalDate to);

    @Query("""
                SELECT d FROM Deal d
                JOIN FETCH d.property p
                JOIN FETCH d.client c
                JOIN FETCH c.agent a
                WHERE p.agency.id = :agencyId
                AND a.id = :agentId
                AND d.createdAt >= :from
                AND d.createdAt <= :to
                ORDER BY d.createdAt DESC
            """)
    List<Deal> findByAgencyAndAgentAndDateRange(
            @Param("agencyId") Long agencyId,
            @Param("agentId") Long agentId,
            @Param("from") LocalDate from,
            @Param("to") LocalDate to);

    @Query("""
                SELECT COUNT(d), SUM(COALESCE(d.paidAmount, 0))
                FROM Deal d
                WHERE d.property.agency.id = :agencyId
                AND d.createdAt >= :from AND d.createdAt <= :to
                AND d.status != com.realestate.Models.Deal.DealStatus.INACTIVE
                AND d.property.listingType IN (
                    com.realestate.Models.Property.ListingType.SALE,
                    com.realestate.Models.Property.ListingType.SOLD
                )
            """)
    List<Object[]> summarizeSalesByAgencyAndDateRange(
            @Param("agencyId") Long agencyId,
            @Param("from") LocalDate from,
            @Param("to") LocalDate to);

    @Query("""
                SELECT COUNT(d), SUM(COALESCE(d.paidAmount, 0))
                FROM Deal d
                WHERE d.property.agency.id = :agencyId
                AND d.client.agent.id = :agentId
                AND d.createdAt >= :from AND d.createdAt <= :to
                AND d.status != com.realestate.Models.Deal.DealStatus.INACTIVE
                AND d.property.listingType IN (
                    com.realestate.Models.Property.ListingType.SALE,
                    com.realestate.Models.Property.ListingType.SOLD
                )
            """)
    List<Object[]> summarizeSalesByAgencyAndAgentAndDateRange(
            @Param("agencyId") Long agencyId,
            @Param("agentId") Long agentId,
            @Param("from") LocalDate from,
            @Param("to") LocalDate to);

    @Query("""
                SELECT COUNT(d), SUM(COALESCE(d.paidAmount, 0))
                FROM Deal d
                WHERE d.property.agency.id = :agencyId
                AND d.createdAt >= :from AND d.createdAt <= :to
                AND d.status != com.realestate.Models.Deal.DealStatus.INACTIVE
                AND d.property.listingType IN (
                    com.realestate.Models.Property.ListingType.RENT,
                    com.realestate.Models.Property.ListingType.RENTED
                )
            """)
    List<Object[]> summarizeRentsByAgencyAndDateRange(
            @Param("agencyId") Long agencyId,
            @Param("from") LocalDate from,
            @Param("to") LocalDate to);

    @Query("""
                SELECT COUNT(d), SUM(COALESCE(d.paidAmount, 0))
                FROM Deal d
                WHERE d.property.agency.id = :agencyId
                AND d.client.agent.id = :agentId
                AND d.createdAt >= :from AND d.createdAt <= :to
                AND d.status != com.realestate.Models.Deal.DealStatus.INACTIVE
                AND d.property.listingType IN (
                    com.realestate.Models.Property.ListingType.RENT,
                    com.realestate.Models.Property.ListingType.RENTED
                )
            """)
    List<Object[]> summarizeRentsByAgencyAndAgentAndDateRange(
            @Param("agencyId") Long agencyId,
            @Param("agentId") Long agentId,
            @Param("from") LocalDate from,
            @Param("to") LocalDate to);

    @Query("""
                SELECT COUNT(d), SUM(COALESCE(d.paidAmount, 0))
                FROM Deal d
                WHERE d.property.agency.id = :agencyId
                AND d.createdAt >= :from AND d.createdAt <= :to
                AND d.status = com.realestate.Models.Deal.DealStatus.INACTIVE
            """)
    List<Object[]> summarizeCancelledByAgencyAndDateRange(
            @Param("agencyId") Long agencyId,
            @Param("from") LocalDate from,
            @Param("to") LocalDate to);

    @Query("""
                SELECT COUNT(d), SUM(COALESCE(d.paidAmount, 0))
                FROM Deal d
                WHERE d.property.agency.id = :agencyId
                AND d.client.agent.id = :agentId
                AND d.createdAt >= :from AND d.createdAt <= :to
                AND d.status = com.realestate.Models.Deal.DealStatus.INACTIVE
            """)
    List<Object[]> summarizeCancelledByAgencyAndAgentAndDateRange(
            @Param("agencyId") Long agencyId,
            @Param("agentId") Long agentId,
            @Param("from") LocalDate from,
            @Param("to") LocalDate to);

    @Query("""
                SELECT new com.realestate.DataObjects.Deal.DealResponse(
                    d.id, d.source,
                    d.property.price, d.property.currency.code,
                    d.notes, d.createdAt,
                    d.client.id, CONCAT(d.client.firstName, ' ', d.client.lastName),
                    d.property.id, d.property.title,
                    d.client.agent.id,
                    CONCAT(d.client.agent.firstName, ' ', d.client.agent.lastName),
                    CASE d.property.listingType
                        WHEN com.realestate.Models.Property.ListingType.SOLD THEN 'SOLD'
                        WHEN com.realestate.Models.Property.ListingType.RENTED THEN 'RENTED'
                        WHEN com.realestate.Models.Property.ListingType.SALE THEN 'SALE'
                        WHEN com.realestate.Models.Property.ListingType.RENT THEN 'RENT'
                        ELSE 'UNKNOWN' END,
                    d.paidAmount,
                    d.nextPaymentDate,
                    CAST(d.status as string),
                    d.cancelAgentNote,
                    d.cancelAdminNote,
                    CAST(d.cancelRequestedAt as string),
                    d.agentSeenResolution
                )
                FROM Deal d
                WHERE d.property.agency.id = :agencyId
                AND d.client.agent.id = :agentId
                ORDER BY d.createdAt DESC
            """)
    List<DealResponse> findAllByAgencyAndAgent(
            @Param("agencyId") Long agencyId,
            @Param("agentId") Long agentId);

    @Query("""
                SELECT COUNT(d) FROM Deal d
                WHERE d.property.agency.id = :agencyId
                AND d.client.agent.id = :agentId
            """)
    long countDealsByAgencyAndAgent(@Param("agencyId") Long agencyId, @Param("agentId") Long agentId);

    @Query("SELECT COUNT(d) FROM Deal d WHERE d.property.agency.id = :agencyId AND d.status = com.realestate.Models.Deal.DealStatus.CANCEL_REQUESTED")
    long countPendingCancellations(@Param("agencyId") Long agencyId);


    @Query("""
                SELECT COUNT(d) FROM Deal d
                WHERE d.property.agency.id = :agencyId
                AND d.client.agent.id = :agentId
                AND d.status IN (com.realestate.Models.Deal.DealStatus.ACTIVE, com.realestate.Models.Deal.DealStatus.INACTIVE)
                AND d.agentSeenResolution = false
            """)
    long countResolvedForAgent(@Param("agencyId") Long agencyId, @Param("agentId") Long agentId);
}
