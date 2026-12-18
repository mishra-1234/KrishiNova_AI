package com.krishinova.backend.repository;

import com.krishinova.backend.entity.Expense;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface ExpenseRepository extends JpaRepository<Expense, Long> {

    Page<Expense> findByFarmerIdOrderByExpenseDateDesc(Long farmerId, Pageable pageable);

    List<Expense> findByFarmerId(Long farmerId);

    List<Expense> findByFarmerIdAndExpenseDateBetween(Long farmerId, LocalDate startDate, LocalDate endDate);

    Optional<Expense> findByIdAndFarmerId(Long id, Long farmerId);
}
