package com.krishinova.backend.repository;

import com.krishinova.backend.entity.GovernmentScheme;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

@Repository
public interface GovernmentSchemeRepository
        extends JpaRepository<GovernmentScheme, Long>, JpaSpecificationExecutor<GovernmentScheme> {

    Page<GovernmentScheme> findAllByOrderByNameAsc(Pageable pageable);
}
