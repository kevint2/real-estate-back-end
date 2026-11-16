package com.realestate.Repositories;

import com.realestate.Models.AgentProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface AgentProfileRepository extends JpaRepository<AgentProfile, Long> {

    @Query("""
        SELECT ap FROM AgentProfile ap
        JOIN FETCH ap.user u
        LEFT JOIN FETCH u.role r
        WHERE u.agency.id = :agencyId
          AND u.active = true
    """)
    List<AgentProfile> findPublicByAgencyId(@Param("agencyId") Long agencyId);

    @Query("""
        SELECT ap FROM AgentProfile ap
        JOIN FETCH ap.user u
        LEFT JOIN FETCH u.role r
        WHERE u.id = :userId
          AND u.agency.id = :agencyId
          AND u.active = true
    """)
    Optional<AgentProfile> findPublicByUserIdAndAgencyId(
            @Param("userId") Long userId,
            @Param("agencyId") Long agencyId
    );
    @Query("SELECT ap FROM AgentProfile ap WHERE ap.user.id = :userId")
    Optional<AgentProfile> findByUser_Id(@Param("userId") Long userId);
}
