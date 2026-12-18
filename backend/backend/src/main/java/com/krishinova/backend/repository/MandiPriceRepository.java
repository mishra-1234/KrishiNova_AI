package com.krishinova.backend.repository;

import com.krishinova.backend.entity.MandiPrice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface MandiPriceRepository extends JpaRepository<MandiPrice, Long>, JpaSpecificationExecutor<MandiPrice> {

    @Query("SELECT DISTINCT m.marketName FROM MandiPrice m ORDER BY m.marketName ASC")
    List<String> findDistinctMarketNames();
}
