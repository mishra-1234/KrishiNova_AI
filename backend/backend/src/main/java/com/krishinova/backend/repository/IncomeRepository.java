package com.krishinova.backend.repository;

import com.krishinova.backend.entity.Income;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface IncomeRepository extends JpaRepository<Income, Long> {

    Page<Income> findByFarmerIdOrderBySaleDateDesc(Long farmerId, Pageable pageable);

    List<Income> findByFarmerId(Long farmerId);

    List<Income> findByFarmerIdAndSaleDateBetween(Long farmerId, LocalDate startDate, LocalDate endDate);
}
