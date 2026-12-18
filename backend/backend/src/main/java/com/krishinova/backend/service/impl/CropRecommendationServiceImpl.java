package com.krishinova.backend.service.impl;

import com.krishinova.backend.dto.request.CropRecommendationRequest;
import com.krishinova.backend.dto.response.CropRecommendationResponse;
import com.krishinova.backend.dto.response.CropRecommendationResponse.RecommendedCropItem;
import com.krishinova.backend.dto.response.PageResponse;
import com.krishinova.backend.entity.Crop;
import com.krishinova.backend.entity.CropRecommendation;
import com.krishinova.backend.entity.Farm;
import com.krishinova.backend.entity.User;
import com.krishinova.backend.exception.ResourceNotFoundException;
import com.krishinova.backend.repository.CropRecommendationRepository;
import com.krishinova.backend.repository.CropRepository;
import com.krishinova.backend.service.CropRecommendationService;
import com.krishinova.backend.service.provider.AiProviderClient;
import com.krishinova.backend.util.FarmerLookupHelper;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

@Service
public class CropRecommendationServiceImpl implements CropRecommendationService {

    private static final ObjectMapper JSON = JsonMapper.builder().build();

    private final CropRecommendationRepository recommendationRepository;
    private final CropRepository cropRepository;
    private final AiProviderClient aiProviderClient;
    private final FarmerLookupHelper lookupHelper;

    public CropRecommendationServiceImpl(
            CropRecommendationRepository recommendationRepository,
            CropRepository cropRepository,
            AiProviderClient aiProviderClient,
            FarmerLookupHelper lookupHelper) {
        this.recommendationRepository = recommendationRepository;
        this.cropRepository = cropRepository;
        this.aiProviderClient = aiProviderClient;
        this.lookupHelper = lookupHelper;
    }

    @Override
    @Transactional
    public CropRecommendationResponse recommendCrops(String email, CropRecommendationRequest request) {
        User farmer = lookupHelper.requireActiveUser(email);
        Farm farm = request.getFarmId() != null
                ? lookupHelper.requireOwnedFarm(request.getFarmId(), farmer.getId())
                : null;

        Optional<List<RecommendedCropItem>> aiItems = aiProviderClient.recommendCrops(request);
        boolean aiConnected = aiItems.isPresent();
        String source = aiConnected ? "AI_MODEL" : "RULE_BASED_FALLBACK";
        List<RecommendedCropItem> items = aiItems.orElseGet(() -> computeRuleBased(request, farm));

        CropRecommendation entity = new CropRecommendation();
        entity.setFarmer(farmer);
        entity.setFarm(farm);
        entity.setSoilPh(request.getSoilPh());
        entity.setNitrogen(request.getNitrogen());
        entity.setPhosphorus(request.getPhosphorus());
        entity.setPotassium(request.getPotassium());
        entity.setTemperature(request.getTemperature());
        entity.setHumidity(request.getHumidity());
        entity.setRainfall(request.getRainfall());
        entity.setSeason(request.getSeason());
        entity.setIrrigationAvailable(request.getIrrigationAvailable());
        entity.setSource(source);
        entity.setRecommendationsJson(serializeItems(items));

        CropRecommendation saved = recommendationRepository.save(entity);
        return toResponse(saved, items, aiConnected);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<CropRecommendationResponse> getMyRecommendations(String email, int page, int size) {
        User farmer = lookupHelper.requireActiveUser(email);
        Page<CropRecommendationResponse> mapped = recommendationRepository
                .findByFarmerIdOrderByCreatedAtDesc(farmer.getId(), FarmerLookupHelper.safePage(page, size))
                .map(rec -> toResponse(rec, deserializeItems(rec.getRecommendationsJson()),
                        "AI_MODEL".equals(rec.getSource())));
        return PageResponse.fromPage(mapped);
    }

    @Override
    @Transactional(readOnly = true)
    public CropRecommendationResponse getRecommendationById(String email, Long id) {
        User farmer = lookupHelper.requireActiveUser(email);
        CropRecommendation entity = recommendationRepository.findByIdAndFarmerId(id, farmer.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Crop recommendation not found"));
        return toResponse(entity, deserializeItems(entity.getRecommendationsJson()),
                "AI_MODEL".equals(entity.getSource()));
    }

    private List<RecommendedCropItem> computeRuleBased(CropRecommendationRequest request, Farm farm) {
        List<Crop> crops = cropRepository.findAll();
        List<RecommendedCropItem> scored = new ArrayList<>();

        for (Crop crop : crops) {
            double score = 0.0;
            List<String> reasons = new ArrayList<>();

            if (crop.getGrowingSeason() == request.getSeason()) {
                score += 35.0;
                reasons.add("matches " + request.getSeason().name() + " season");
            }
            if (request.getSoilPh() >= crop.getMinPh() && request.getSoilPh() <= crop.getMaxPh()) {
                score += 25.0;
                reasons.add("soil pH " + request.getSoilPh() + " is within optimal "
                        + crop.getMinPh() + "-" + crop.getMaxPh() + " range");
            }
            if (request.getTemperature() >= crop.getMinTemperatureC()
                    && request.getTemperature() <= crop.getMaxTemperatureC()) {
                score += 20.0;
                reasons.add("temperature " + request.getTemperature() + "°C fits "
                        + crop.getMinTemperatureC() + "-" + crop.getMaxTemperatureC() + "°C range");
            }
            if (farm != null && crop.getSuitableSoilTypes().contains(farm.getSoilType().name())) {
                score += 15.0;
                reasons.add("farm soil type (" + farm.getSoilType() + ") is suitable");
            } else {
                score += 5.0;
            }
            if (Boolean.TRUE.equals(request.getIrrigationAvailable()) || !crop.getWaterRequirement().startsWith("High")) {
                score += 5.0;
            }

            String explanation = reasons.isEmpty()
                    ? "Evaluated using baseline crop catalog rules."
                    : "Rule-based match: " + String.join("; ", reasons) + ".";
            String precautions = Boolean.FALSE.equals(request.getIrrigationAvailable())
                    && crop.getWaterRequirement().startsWith("High")
                    ? "High water crop selected without confirmed irrigation; verify local rainfall reliability."
                    : "Validate local seed variety and soil micronutrients before sowing.";

            scored.add(new RecommendedCropItem(
                    crop.getName(),
                    Math.min(100.0, score),
                    crop.getGrowthDurationDays(),
                    crop.getWaterRequirement(),
                    crop.getGrowingSeason(),
                    explanation,
                    precautions
            ));
        }

        return scored.stream()
                .sorted(Comparator.comparingDouble(RecommendedCropItem::getSuitabilityScore).reversed())
                .limit(3)
                .toList();
    }

    private CropRecommendationResponse toResponse(
            CropRecommendation entity,
            List<RecommendedCropItem> items,
            boolean aiConnected) {
        CropRecommendationResponse response = new CropRecommendationResponse();
        response.setId(entity.getId());
        response.setFarmId(entity.getFarm() != null ? entity.getFarm().getId() : null);
        response.setSource(entity.getSource());
        response.setAiProviderConnected(aiConnected);
        response.setNotice(aiConnected
                ? "Generated by external AI model service."
                : "External ML service unavailable; generated using transparent rule-based agronomy matching.");
        response.setRecommendedCrops(items);
        response.setCreatedAt(entity.getCreatedAt());
        return response;
    }

    private String serializeItems(List<RecommendedCropItem> items) {
        return JSON.writeValueAsString(items);
    }

    private List<RecommendedCropItem> deserializeItems(String raw) {
        return JSON.readValue(raw, new TypeReference<>() {
        });
    }
}
