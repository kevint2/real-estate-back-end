package com.realestate.Repositories;

import com.realestate.Models.PropertyPhoto;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface PropertyPhotoRepository extends JpaRepository<PropertyPhoto, Long> {

    @Query("SELECT p FROM PropertyPhoto p WHERE p.property.id = :propertyId ORDER BY p.imagePosition ASC")
    List<PropertyPhoto> findByPropertyIdOrderByImagePositionAsc(@Param("propertyId") Long propertyId);

    @Modifying
    @Query("UPDATE PropertyPhoto p SET p.isPrimary = false WHERE p.property.id = :propertyId")
    void clearPrimaryForProperty(@Param("propertyId") Long propertyId);
    interface PrimaryPhotoRow {
        Long getPropertyId();
        String getFileName();
    }

    @Query("""
        SELECT ph.property.id AS propertyId, ph.fileName AS fileName
        FROM PropertyPhoto ph
        WHERE ph.property.id IN :propertyIds AND ph.isPrimary = true
    """)
    List<PrimaryPhotoRow> findPrimaryPhotosByPropertyIds(@Param("propertyIds") Collection<Long> propertyIds);
}
