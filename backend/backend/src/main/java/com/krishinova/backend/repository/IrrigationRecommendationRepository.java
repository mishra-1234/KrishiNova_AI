package com.krishinova.backend.repository;

import com.krishinova.backend.entity.IrrigationRecommendation;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface IrrigationRecommendationRepository extends JpaRepository<IrrigationRecommendation, Long> {

    Page<IrrigationRecommendation> findByFarmerIdOrderByCreatedAtDesc(Long farmerId, Pageable pageable);
}
