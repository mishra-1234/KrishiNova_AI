package com.krishinova.backend.repository;

import com.krishinova.backend.entity.Crop;
import com.krishinova.backend.enums.Season;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface CropRepository extends JpaRepository<Crop, Long> {

    Optional<Crop> findByNameIgnoreCase(String name);

    Page<Crop> findByGrowingSeasonOrderByNameAsc(Season growingSeason, Pageable pageable);

    Page<Crop> findAllByOrderByNameAsc(Pageable pageable);
}
