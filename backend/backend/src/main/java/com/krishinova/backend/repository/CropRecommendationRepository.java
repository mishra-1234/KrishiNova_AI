package com.krishinova.backend.repository;

import com.krishinova.backend.entity.CropRecommendation;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface CropRecommendationRepository extends JpaRepository<CropRecommendation, Long> {

    Page<CropRecommendation> findByFarmerIdOrderByCreatedAtDesc(Long farmerId, Pageable pageable);

    Optional<CropRecommendation> findByIdAndFarmerId(Long id, Long farmerId);
}
