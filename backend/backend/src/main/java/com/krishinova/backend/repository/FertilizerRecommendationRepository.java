package com.krishinova.backend.repository;

import com.krishinova.backend.entity.FertilizerRecommendation;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface FertilizerRecommendationRepository extends JpaRepository<FertilizerRecommendation, Long> {

    Page<FertilizerRecommendation> findByFarmerIdOrderByCreatedAtDesc(Long farmerId, Pageable pageable);

    Optional<FertilizerRecommendation> findByIdAndFarmerId(Long id, Long farmerId);
}
