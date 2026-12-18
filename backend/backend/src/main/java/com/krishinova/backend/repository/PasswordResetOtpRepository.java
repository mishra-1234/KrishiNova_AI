package com.krishinova.backend.repository;

import com.krishinova.backend.entity.PasswordResetOtp;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface PasswordResetOtpRepository extends JpaRepository<PasswordResetOtp, Long> {

    Optional<PasswordResetOtp> findTopByEmailOrderByCreatedAtDescIdDesc(String email);

    @Modifying
    @Query("UPDATE PasswordResetOtp o SET o.invalidated = true WHERE o.email = :email AND o.invalidated = false AND o.used = false")
    int invalidateActiveOtpsByEmail(@Param("email") String email);
}
