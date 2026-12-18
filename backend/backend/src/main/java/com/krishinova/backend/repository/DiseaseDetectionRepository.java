package com.krishinova.backend.repository;

import com.krishinova.backend.entity.DiseaseDetection;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface DiseaseDetectionRepository extends JpaRepository<DiseaseDetection, Long> {

    Page<DiseaseDetection> findByFarmerIdOrderByDetectedAtDesc(Long farmerId, Pageable pageable);

    Optional<DiseaseDetection> findByIdAndFarmerId(Long id, Long farmerId);
}
