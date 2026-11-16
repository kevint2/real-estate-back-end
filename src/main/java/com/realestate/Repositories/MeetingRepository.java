package com.realestate.Repositories;
import com.realestate.DataObjects.Meeting.MeetingResponse;
import com.realestate.Models.Meeting;
import jakarta.transaction.Transactional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
@Repository
public interface MeetingRepository extends JpaRepository<Meeting, Long> {

    @Query("""
            SELECT new com.realestate.DataObjects.Meeting.MeetingResponse(
                m.id,
                CONCAT(m.client.firstName, ' ', m.client.lastName),
                m.property.title,
                CONCAT(m.agent.firstName, ' ', m.agent.lastName),
                m.scheduledAt,
                m.status
            )
            FROM Meeting m
            WHERE m.agent.agency.id = :agencyId
            AND m.scheduledAt >= :start
            AND m.scheduledAt <= :end
            ORDER BY m.id DESC
            """)
    List<MeetingResponse> findTodayByAgency(@Param("agencyId") Long agencyId,
                                            @Param("start") LocalDateTime start,
                                            @Param("end") LocalDateTime end);

    @Query("""
            SELECT new com.realestate.DataObjects.Meeting.MeetingResponse(
                m.id,
                CONCAT(m.client.firstName, ' ', m.client.lastName),
                m.property.title,
                CONCAT(m.agent.firstName, ' ', m.agent.lastName),
                m.scheduledAt,
                m.status
            )
            FROM Meeting m
            WHERE m.agent.agency.id = :agencyId
            ORDER BY m.id DESC
            """)
    List<MeetingResponse> findAllByAgency(@Param("agencyId") Long agencyId);

    @Query("""
            SELECT new com.realestate.DataObjects.Meeting.MeetingResponse(
                m.id,
                CONCAT(m.client.firstName, ' ', m.client.lastName),
                m.property.title,
                CONCAT(m.agent.firstName, ' ', m.agent.lastName),
                m.scheduledAt,
                m.status
            )
            FROM Meeting m
          
            WHERE m.agent.agency.id = :agencyId
            AND m.scheduledAt >= :from
            AND m.status NOT IN ('COMPLETED', 'CANCELLED')
            ORDER BY m.id DESC
            """)
    List<MeetingResponse> findUpcomingByAgency(@Param("agencyId") Long agencyId,
                                               @Param("from") LocalDateTime from);

    @Query("""
            SELECT new com.realestate.DataObjects.Meeting.MeetingResponse(
                m.id,
                CONCAT(m.client.firstName, ' ', m.client.lastName),
                m.property.title,
                CONCAT(m.agent.firstName, ' ', m.agent.lastName),
                m.scheduledAt,
                m.status
            )
            FROM Meeting m
            WHERE m.agent.agency.id = :agencyId
            AND m.scheduledAt >= :start
            AND m.scheduledAt < :end
            ORDER BY m.id DESC
            """)
    List<MeetingResponse> findMonthByAgency(@Param("agencyId") Long agencyId,
                                            @Param("start") LocalDateTime start,
                                            @Param("end") LocalDateTime end);

    @Modifying(clearAutomatically = true)
    @Transactional
    @Query("DELETE FROM Meeting m WHERE m.property.id = :propertyId")
    void deleteByPropertyId(@Param("propertyId") Long propertyId);

    @Modifying(clearAutomatically = true)
    @Transactional
    @Query("DELETE FROM Meeting m WHERE m.client.id = :clientId")
    void deleteByClientId(@Param("clientId") Long clientId);

    @Query("""
            SELECT new com.realestate.DataObjects.Meeting.MeetingResponse(
                m.id,
                CONCAT(m.client.firstName, ' ', m.client.lastName),
                m.property.title,
                CONCAT(m.agent.firstName, ' ', m.agent.lastName),
                m.scheduledAt,
                m.status
            )
            FROM Meeting m
            WHERE m.agent.agency.id = :agencyId
            AND m.agent.id = :agentId
            ORDER BY m.id DESC
            """)
    List<MeetingResponse> findAllByAgencyAndAgent(@Param("agencyId") Long agencyId,
                                                  @Param("agentId") Long agentId);

    @Query("""
            SELECT new com.realestate.DataObjects.Meeting.MeetingResponse(
                m.id,
                CONCAT(m.client.firstName, ' ', m.client.lastName),
                m.property.title,
                CONCAT(m.agent.firstName, ' ', m.agent.lastName),
                m.scheduledAt,
                m.status
            )
            FROM Meeting m
            WHERE m.agent.agency.id = :agencyId
            AND m.agent.id = :agentId
            AND m.scheduledAt >= :start
            AND m.scheduledAt < :end
            ORDER BY m.id DESC
            """)
    List<MeetingResponse> findTodayByAgencyAndAgent(@Param("agencyId") Long agencyId,
                                                    @Param("agentId") Long agentId,
                                                    @Param("start") LocalDateTime start,
                                                    @Param("end") LocalDateTime end);

    @Query("""
            SELECT new com.realestate.DataObjects.Meeting.MeetingResponse(
                m.id,
                CONCAT(m.client.firstName, ' ', m.client.lastName),
                m.property.title,
                CONCAT(m.agent.firstName, ' ', m.agent.lastName),
                m.scheduledAt,
                m.status
            )
            FROM Meeting m
            WHERE m.agent.agency.id = :agencyId
            AND m.agent.id = :agentId
            AND m.scheduledAt > :now
            AND m.status NOT IN ('COMPLETED', 'CANCELLED')
            ORDER BY m.id DESC
            """)
    List<MeetingResponse> findUpcomingByAgencyAndAgent(@Param("agencyId") Long agencyId,
                                                       @Param("agentId") Long agentId,
                                                       @Param("now") LocalDateTime now);

    @Query("""
            SELECT new com.realestate.DataObjects.Meeting.MeetingResponse(
                m.id,
                CONCAT(m.client.firstName, ' ', m.client.lastName),
                m.property.title,
                CONCAT(m.agent.firstName, ' ', m.agent.lastName),
                m.scheduledAt,
                m.status
            )
            FROM Meeting m
            
            WHERE m.agent.agency.id = :agencyId
            AND m.agent.id = :agentId
            AND m.scheduledAt >= :start
            AND m.scheduledAt < :end
            ORDER BY m.id DESC
            """)
    List<MeetingResponse> findMonthByAgencyAndAgent(@Param("agencyId") Long agencyId,
                                                    @Param("agentId") Long agentId,
                                                    @Param("start") LocalDateTime start,
                                                    @Param("end") LocalDateTime end);

    @Query("""
            SELECT new com.realestate.DataObjects.Meeting.MeetingResponse(
                m.id,
                CONCAT(m.client.firstName, ' ', m.client.lastName),
                m.property.title,
                CONCAT(m.agent.firstName, ' ', m.agent.lastName),
                m.scheduledAt,
                m.status
            )
            FROM Meeting m
            WHERE m.id = :id
            """)
    Optional<MeetingResponse> findProjectedById(@Param("id") Long id);
}
