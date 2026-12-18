package com.krishinova.backend.repository;

import com.krishinova.backend.entity.CropCycle;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface CropCycleRepository extends JpaRepository<CropCycle, Long> {

    Page<CropCycle> findByFarmFarmerIdOrderBySowingDateDesc(Long farmerId, Pageable pageable);

    List<CropCycle> findByFarmFarmerId(Long farmerId);

    List<CropCycle> findByFarmFarmerIdAndSowingDateBetween(Long farmerId, LocalDate start, LocalDate end);

    Optional<CropCycle> findByIdAndFarmFarmerId(Long id, Long farmerId);
}
