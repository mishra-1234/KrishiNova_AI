package com.krishinova.backend.repository;

import com.krishinova.backend.entity.SoilRecord;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SoilRecordRepository extends JpaRepository<SoilRecord, Long> {

    Page<SoilRecord> findByFarmFarmerIdOrderByRecordedAtDesc(Long farmerId, Pageable pageable);

    List<SoilRecord> findByFarmIdAndFarmFarmerIdOrderByRecordedAtDesc(Long farmId, Long farmerId);

    Optional<SoilRecord> findByIdAndFarmFarmerId(Long id, Long farmerId);
}
