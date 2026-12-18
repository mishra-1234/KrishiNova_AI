package com.krishinova.backend.repository;

import com.krishinova.backend.entity.Farm;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface FarmRepository extends JpaRepository<Farm, Long> {

    List<Farm> findByFarmerIdOrderByCreatedAtDesc(Long farmerId);

    Optional<Farm> findByIdAndFarmerId(Long id, Long farmerId);

    Page<Farm> findAllByOrderByCreatedAtDesc(Pageable pageable);
}
