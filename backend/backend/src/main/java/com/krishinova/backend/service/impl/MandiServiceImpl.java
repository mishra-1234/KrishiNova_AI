package com.krishinova.backend.service.impl;

import com.krishinova.backend.dto.response.MandiPriceResponse;
import com.krishinova.backend.dto.response.PageResponse;
import com.krishinova.backend.entity.MandiPrice;
import com.krishinova.backend.repository.MandiPriceRepository;
import com.krishinova.backend.service.MandiService;
import com.krishinova.backend.service.provider.MandiDataProvider;
import com.krishinova.backend.util.FarmerLookupHelper;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
public class MandiServiceImpl implements MandiService {

    private final MandiPriceRepository repository;
    private final MandiDataProvider mandiDataProvider;

    public MandiServiceImpl(MandiPriceRepository repository, MandiDataProvider mandiDataProvider) {
        this.repository = repository;
        this.mandiDataProvider = mandiDataProvider;
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<MandiPriceResponse> getPrices(
            String crop, String state, String district, String market, LocalDate date, int page, int size) {
        if (mandiDataProvider.isConfigured()) {
            List<MandiPriceResponse> live = mandiDataProvider.fetchPrices(crop, state, district, market, date);
            Pageable pageable = FarmerLookupHelper.safePage(page, size);
            int start = (int) Math.min(pageable.getOffset(), live.size());
            int end = Math.min(start + pageable.getPageSize(), live.size());
            Page<MandiPriceResponse> pageSlice = new PageImpl<>(live.subList(start, end), pageable, live.size());
            return PageResponse.fromPage(pageSlice);
        }

        Specification<MandiPrice> spec = buildSpec(crop, state, district, market, date);
        Page<MandiPrice> stored = repository.findAll(
                spec,
                org.springframework.data.domain.PageRequest.of(
                        Math.max(0, page), Math.min(Math.max(1, size), 100),
                        Sort.by(Sort.Direction.DESC, "recordedDate"))
        );

        if (stored.isEmpty()) {
            // Do not fabricate fake market prices; invoke provider which cleanly throws ServiceUnavailableException
            mandiDataProvider.fetchPrices(crop, state, district, market, date);
        }

        return PageResponse.fromPage(stored.map(MandiPriceResponse::fromEntity));
    }

    @Override
    @Transactional(readOnly = true)
    public List<MandiPriceResponse> getPricesByCrop(String cropName, String state, String district, LocalDate date) {
        return getPrices(cropName, state, district, null, date, 0, 50).getContent();
    }

    @Override
    @Transactional(readOnly = true)
    public List<String> getMarkets(String state, String district) {
        if (mandiDataProvider.isConfigured()) {
            return mandiDataProvider.fetchMarkets(state, district);
        }
        List<String> markets = repository.findDistinctMarketNames();
        if (markets.isEmpty()) {
            return mandiDataProvider.fetchMarkets(state, district);
        }
        return markets;
    }

    private Specification<MandiPrice> buildSpec(
            String crop, String state, String district, String market, LocalDate date) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (crop != null && !crop.isBlank()) {
                predicates.add(cb.equal(cb.lower(root.get("cropName")), crop.trim().toLowerCase(Locale.ROOT)));
            }
            if (state != null && !state.isBlank()) {
                predicates.add(cb.equal(cb.lower(root.get("state")), state.trim().toLowerCase(Locale.ROOT)));
            }
            if (district != null && !district.isBlank()) {
                predicates.add(cb.equal(cb.lower(root.get("district")), district.trim().toLowerCase(Locale.ROOT)));
            }
            if (market != null && !market.isBlank()) {
                predicates.add(cb.equal(cb.lower(root.get("marketName")), market.trim().toLowerCase(Locale.ROOT)));
            }
            if (date != null) {
                predicates.add(cb.equal(root.get("recordedDate"), date));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
