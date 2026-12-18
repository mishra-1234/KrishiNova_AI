package com.krishinova.backend.repository;

import com.krishinova.backend.entity.FarmActivity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface FarmActivityRepository extends JpaRepository<FarmActivity, Long> {

    Page<FarmActivity> findByFarmerIdOrderByScheduledDateAsc(Long farmerId, Pageable pageable);

    Optional<FarmActivity> findByIdAndFarmerId(Long id, Long farmerId);
}
