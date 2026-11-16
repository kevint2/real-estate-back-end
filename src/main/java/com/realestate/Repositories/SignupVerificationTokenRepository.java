package com.realestate.Repositories;

import com.realestate.Models.SignupVerificationToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

public interface SignupVerificationTokenRepository extends JpaRepository<SignupVerificationToken, Long> {

    @Query("SELECT t FROM SignupVerificationToken t WHERE t.tokenHash = :tokenHash")
    Optional<SignupVerificationToken> findByTokenHash(@Param("tokenHash") String tokenHash);

    @Modifying
    @Transactional
    @Query("DELETE FROM SignupVerificationToken t WHERE t.user.id = :userId")
    void deleteByUserId(@Param("userId") Long userId);
}
