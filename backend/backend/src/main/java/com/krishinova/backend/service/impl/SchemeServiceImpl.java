package com.krishinova.backend.service.impl;

import com.krishinova.backend.dto.response.GovernmentSchemeResponse;
import com.krishinova.backend.dto.response.PageResponse;
import com.krishinova.backend.entity.GovernmentScheme;
import com.krishinova.backend.exception.ResourceNotFoundException;
import com.krishinova.backend.repository.GovernmentSchemeRepository;
import com.krishinova.backend.service.SchemeService;
import com.krishinova.backend.util.FarmerLookupHelper;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
public class SchemeServiceImpl implements SchemeService {

    private final GovernmentSchemeRepository schemeRepository;

    public SchemeServiceImpl(GovernmentSchemeRepository schemeRepository) {
        this.schemeRepository = schemeRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<GovernmentSchemeResponse> getAllSchemes(int page, int size) {
        Page<GovernmentSchemeResponse> mapped = schemeRepository
                .findAllByOrderByNameAsc(FarmerLookupHelper.safePage(page, size))
                .map(GovernmentSchemeResponse::fromEntity);
        return PageResponse.fromPage(mapped);
    }

    @Override
    @Transactional(readOnly = true)
    public GovernmentSchemeResponse getSchemeById(Long id) {
        GovernmentScheme scheme = schemeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Government scheme not found"));
        return GovernmentSchemeResponse.fromEntity(scheme);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<GovernmentSchemeResponse> searchSchemes(String query, String state, int page, int size) {
        Specification<GovernmentScheme> spec = (root, cq, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (query != null && !query.isBlank()) {
                String pattern = "%" + query.trim().toLowerCase(Locale.ROOT) + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("name")), pattern),
                        cb.like(cb.lower(root.get("description")), pattern),
                        cb.like(cb.lower(root.get("benefits")), pattern)
                ));
            }
            if (state != null && !state.isBlank()) {
                String statePattern = "%" + state.trim().toLowerCase(Locale.ROOT) + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("stateApplicability")), statePattern),
                        cb.equal(cb.lower(root.get("stateApplicability")), "all india")
                ));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Page<GovernmentSchemeResponse> mapped = schemeRepository.findAll(
                spec,
                org.springframework.data.domain.PageRequest.of(
                        Math.max(0, page), Math.min(Math.max(1, size), 100), Sort.by("name").ascending())
        ).map(GovernmentSchemeResponse::fromEntity);
        return PageResponse.fromPage(mapped);
    }
}
