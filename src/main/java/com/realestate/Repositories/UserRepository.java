package com.realestate.Repositories;

import com.realestate.Models.User;
import com.realestate.DataObjects.User.UserSummaryDTO;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import com.realestate.DataObjects.Dashboard.AgentPerformanceDTO;


import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    @Query("SELECT CASE WHEN COUNT(u) > 0 THEN true ELSE false END FROM User u WHERE u.email = :email")
    boolean existsByEmail(@Param("email") String email);

    @Query("SELECT u FROM User u WHERE u.username = :username")
    Optional<User> findByUsername(@Param("username") String username);

    @Query("SELECT CASE WHEN COUNT(u) > 0 THEN true ELSE false END FROM User u WHERE u.username = :username")
    boolean existsByUsername(@Param("username") String username);


    @Query("""
        SELECT new com.realestate.DataObjects.User.UserSummaryDTO(
            u.id, u.firstName, u.lastName, u.email, u.phone, u.active, u.createdAt
        )
        FROM User u
        WHERE u.agency.id = :agencyId AND u.active = true
        ORDER BY u.firstName
    """)
    List<UserSummaryDTO> findActiveByAgency(@Param("agencyId") Long agencyId);

    @Query("""
        SELECT new com.realestate.DataObjects.Dashboard.AgentPerformanceDTO(
            u.firstName, u.lastName,
            COALESCE((SELECT COUNT(DISTINCT p2) FROM Property p2
                 JOIN p2.assignments up2
                 WHERE up2.user = u
                 AND p2.listingType NOT IN (
                     com.realestate.Models.Property.ListingType.SOLD,
                     com.realestate.Models.Property.ListingType.RENTED)), 0L),
            COALESCE((SELECT COUNT(DISTINCT d2) FROM Deal d2
                 JOIN d2.property p3
                 JOIN p3.assignments up3
                 WHERE up3.user = u), 0L))
        FROM User u
        JOIN u.role r
        WHERE r.authority = 'ROLE_AGENT'
        AND u.agency.id = :agencyId
        GROUP BY u.id, u.firstName, u.lastName
    """)
    List<AgentPerformanceDTO> findAgentPerformanceByAgency(@Param("agencyId") Long agencyId);

    @Query("SELECT DISTINCT u FROM User u JOIN u.role r LEFT JOIN FETCH u.agentProfile WHERE u.agency.id = :agencyId AND r.authority = :authority")
    List<User> findByAgencyIdAndRoleAuthority(@Param("agencyId") Long agencyId, @Param("authority") String authority);

    @Query("""
        SELECT new com.realestate.DataObjects.Dashboard.AgentPerformanceDTO(
            u.firstName, u.lastName,
            COALESCE((SELECT COUNT(DISTINCT p2) FROM Property p2
                 JOIN p2.assignments up2
                 WHERE up2.user = u
                 AND p2.listingType NOT IN (
                     com.realestate.Models.Property.ListingType.SOLD,
                     com.realestate.Models.Property.ListingType.RENTED)), 0L),
            COALESCE((SELECT COUNT(DISTINCT d2) FROM Deal d2
                 JOIN d2.property p3
                 JOIN p3.assignments up3
                 WHERE up3.user = u), 0L))
        FROM User u
        JOIN u.role r
        WHERE r.authority = 'ROLE_AGENT'
        AND u.agency.id = :agencyId
        AND u.id = :userId
        GROUP BY u.id, u.firstName, u.lastName
    """)
    List<AgentPerformanceDTO> findAgentPerformanceByAgencyAndUserId(
            @Param("agencyId") Long agencyId,
            @Param("userId") Long userId);
    @Query("""
    SELECT DISTINCT u FROM User u
    JOIN FETCH u.role r
    WHERE u.agency.id = :agencyId
      AND u.active = true
      AND r.authority = 'ROLE_AGENT'
    ORDER BY u.firstName, u.lastName
""")
    List<User> findActiveAgentsByAgencyId(@Param("agencyId") Long agencyId);

    @Query("""
    SELECT DISTINCT u FROM User u
    JOIN FETCH u.role r
    WHERE u.id = :id
      AND u.agency.id = :agencyId
      AND u.active = true
      AND r.authority = 'ROLE_AGENT'
""")
    Optional<User> findActiveAgentByIdAndAgencyId(
            @Param("id") Long id,
            @Param("agencyId") Long agencyId
    );
}
