package com.realestate.Repositories;

import com.realestate.Models.Agency;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AgencyRepository extends JpaRepository<Agency, Long> {

    @Query(value = """
    SELECT EXISTS (
        SELECT 1
        FROM agency a
        WHERE a.email = :email
    )
    """, nativeQuery = true)
    boolean existsByEmail(@Param("email") String email);
}
