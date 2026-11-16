package com.realestate.Repositories;

import com.realestate.Models.Specialty;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface SpecialtyRepository extends JpaRepository<Specialty, Long> {
    @Query("SELECT s FROM Specialty s WHERE s.name = :name")
    Optional<Specialty> findByName(@Param("name") String name);
}
