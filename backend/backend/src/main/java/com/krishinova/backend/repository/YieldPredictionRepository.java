package com.krishinova.backend.repository;

import com.krishinova.backend.entity.YieldPrediction;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface YieldPredictionRepository extends JpaRepository<YieldPrediction, Long> {

    Page<YieldPrediction> findByFarmerIdOrderByCreatedAtDesc(Long farmerId, Pageable pageable);

    List<YieldPrediction> findByFarmerId(Long farmerId);

    Optional<YieldPrediction> findByIdAndFarmerId(Long id, Long farmerId);
}
