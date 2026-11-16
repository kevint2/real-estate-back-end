package com.realestate.Repositories;

import com.realestate.Models.UserProperty;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface UserPropertyRepository extends JpaRepository<UserProperty, Long> {


    @Modifying(clearAutomatically = true)
    @Transactional
    @Query("DELETE FROM UserProperty up WHERE up.property.id = :propertyId")
    void deleteByPropertyId(@Param("propertyId") Long propertyId);



    @Query("SELECT up.property.id, u.firstName, u.lastName FROM UserProperty up JOIN up.user u WHERE up.property.id IN :propertyIds")
    List<Object[]> findAgentNamesByPropertyIds(@Param("propertyIds") List<Long> propertyIds);

    @Query("SELECT up.property.id, up.user.id, CONCAT(up.user.firstName, ' ', up.user.lastName) FROM UserProperty up WHERE up.property.id IN :propertyIds")
    List<Object[]> findAgentIdAndNameByPropertyIds(@Param("propertyIds") Collection<Long> propertyIds);

    @Query("SELECT up.property.id, up.user.id FROM UserProperty up WHERE up.property.id IN :propertyIds")
    List<Object[]> findAgentIdsByPropertyIds(@Param("propertyIds") Collection<Long> propertyIds);

    @Query("SELECT up FROM UserProperty up LEFT JOIN FETCH up.user WHERE up.property.id = :propertyId")
    List<UserProperty> findAllByPropertyId(@Param("propertyId") Long propertyId);
}
