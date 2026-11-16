package com.realestate.Repositories;

import com.realestate.Models.Zone;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ZoneRepository extends JpaRepository<Zone, Long> {

    @Query("SELECT z FROM Zone z JOIN FETCH z.city")
    List<Zone> findAllWithCity();

    @Query("SELECT z FROM Zone z JOIN FETCH z.city WHERE (z.agency IS NULL OR z.agency.id = :agencyId)")
    List<Zone> findAllForAgency(@Param("agencyId") Long agencyId);
}