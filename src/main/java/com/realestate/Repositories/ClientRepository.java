package com.realestate.Repositories;

import com.realestate.DataObjects.Client.ClientResponse;
import com.realestate.Models.Client;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ClientRepository extends JpaRepository<Client, Long> {

    @Query("""
                SELECT COUNT(c) FROM Client c
                WHERE c.active = true
                AND c.agent.agency.id = :agencyId
            """)
    long countActiveByAgencyId(@Param("agencyId") Long agencyId);

    @Query("""
                SELECT COUNT(c) FROM Client c
                WHERE c.active = true
                AND c.agent.id = :agentId
            """)
    long countActiveByAgentId(@Param("agentId") Long agentId);

    @Query("""
                SELECT new com.realestate.DataObjects.Client.ClientResponse(
                    c.id, c.firstName, c.lastName, c.email, c.phone,
                    c.notes, c.source, c.active, c.createdAt,
                    CAST(c.status AS string),
                    p.id, p.title,
                    a.id,
                    CASE WHEN a.id IS NOT NULL THEN CONCAT(a.firstName, ' ', a.lastName) ELSE NULL END
                )
                FROM Client c
                LEFT JOIN c.property p
                LEFT JOIN c.agent a
                WHERE p.agency.id = :agencyId
                ORDER BY c.createdAt DESC
            """)
    List<ClientResponse> findByAgencyId(
            @Param("agencyId") Long agencyId
    );

    @Query("""
                SELECT new com.realestate.DataObjects.Client.ClientResponse(
                    c.id, c.firstName, c.lastName, c.email, c.phone,
                    c.notes, c.source, c.active, c.createdAt,
                    CAST(c.status AS string),
                    p.id, p.title,
                    a.id,
                    CASE WHEN a.id IS NOT NULL THEN CONCAT(a.firstName, ' ', a.lastName) ELSE NULL END
                )
                FROM Client c
                LEFT JOIN c.property p
                LEFT JOIN c.agent a
                WHERE p.agency.id = :agencyId
                AND c.agent.id = :agentId
                ORDER BY c.createdAt DESC
            """)
    List<ClientResponse> findByAgencyIdAndAgentId(
            @Param("agencyId") Long agencyId,
            @Param("agentId") Long agentId
    );

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query(value = """
                DELETE FROM client
                WHERE property_id = :propertyId
            """, nativeQuery = true)
    void unlinkPropertyFromClients(@Param("propertyId") Long propertyId);

    @Query("""
                SELECT c FROM Client c
                WHERE c.property.id = :propertyId
                AND c.active = true
            """)
    List<Client> findActiveByPropertyId(@Param("propertyId") Long propertyId);

    @Query("""
                SELECT c.property.id FROM Client c
                WHERE c.email = :email
                AND c.property.id IN :propertyIds
            """)
    List<Long> findAssignedPropertyIds(
            @Param("email") String email,
            @Param("propertyIds") List<Long> propertyIds
    );

    @Query("""
                SELECT CASE WHEN COUNT(c) > 0 THEN true ELSE false END
                FROM Client c
                LEFT JOIN c.agent a
                LEFT JOIN c.property p
                WHERE c.id = :id
                  AND (
                    (a IS NOT NULL AND a.agency.id = :agencyId)
                    OR (p IS NOT NULL AND p.agency.id = :agencyId)
                  )
            """)
    boolean existsByIdAndAgencyId(@Param("id") Long id, @Param("agencyId") Long agencyId);
}