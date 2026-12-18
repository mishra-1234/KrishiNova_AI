package com.krishinova.backend.service.provider;

import com.krishinova.backend.dto.request.CropRecommendationRequest;
import com.krishinova.backend.dto.request.YieldPredictionRequest;
import com.krishinova.backend.dto.response.CropRecommendationResponse;
import com.krishinova.backend.dto.response.RiceDiseasePredictionResponse;
import com.krishinova.backend.dto.response.RiceDiseasePredictionResponse.DiseaseCandidate;
import com.krishinova.backend.entity.Crop;
import com.krishinova.backend.exception.BadRequestException;
import com.krishinova.backend.exception.ServiceUnavailableException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageConversionException;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Component
public class PythonFastApiAiClient implements AiProviderClient {

    private static final Logger log = LoggerFactory.getLogger(PythonFastApiAiClient.class);
    private static final ObjectMapper JSON = JsonMapper.builder().build();

    private final RestClient restClient;
    private final RestClient riceDiseaseRestClient;
    private final boolean aiEnabled;
    private final String baseUrl;
    private final boolean riceDiseaseAiEnabled;
    private final String riceDiseaseBaseUrl;

    public PythonFastApiAiClient(
            RestClient externalRestClient,
            @Value("${app.ai.enabled:false}") boolean aiEnabled,
            @Value("${app.ai.base-url:}") String baseUrl) {
        this(externalRestClient, externalRestClient, aiEnabled, baseUrl, aiEnabled, baseUrl);
    }

    @Autowired
    public PythonFastApiAiClient(
            RestClient externalRestClient,
            @Qualifier("riceDiseaseRestClient") RestClient riceDiseaseRestClient,
            @Value("${app.ai.enabled:false}") boolean aiEnabled,
            @Value("${app.ai.base-url:}") String baseUrl,
            @Value("${app.ai.rice-disease.enabled:true}") boolean riceDiseaseAiEnabled,
            @Value("${app.ai.rice-disease.base-url:http://127.0.0.1:8000}") String riceDiseaseBaseUrl) {
        this.restClient = externalRestClient;
        this.riceDiseaseRestClient = riceDiseaseRestClient;
        this.aiEnabled = aiEnabled;
        this.baseUrl = normalizeUrl(baseUrl);
        this.riceDiseaseAiEnabled = riceDiseaseAiEnabled;
        this.riceDiseaseBaseUrl = normalizeUrl(riceDiseaseBaseUrl);
    }

    @Override
    @SuppressWarnings("unchecked")
    public Optional<List<CropRecommendationResponse.RecommendedCropItem>> recommendCrops(
            CropRecommendationRequest request) {
        if (!isConfigured()) {
            return Optional.empty();
        }
        try {
            CropRecommendationAiPayload response = restClient.post()
                    .uri(baseUrl + "/ai/crop-recommendation")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(request)
                    .retrieve()
                    .body(CropRecommendationAiPayload.class);
            if (response != null && response.recommendations() != null && !response.recommendations().isEmpty()) {
                return Optional.of(response.recommendations());
            }
        } catch (RestClientException ex) {
            log.warn("Python AI crop recommendation service unavailable, falling back to rule-based logic: {}",
                    ex.getMessage());
        }
        return Optional.empty();
    }

    @Override
    public Optional<YieldPredictionAiResult> predictYield(YieldPredictionRequest request, Crop crop) {
        if (!isConfigured()) {
            return Optional.empty();
        }
        try {
            Map<String, Object> payload = Map.of(
                    "cropName", crop.getName(),
                    "cultivatedArea", request.getCultivatedArea(),
                    "soilPh", request.getSoilPh(),
                    "nitrogen", request.getNitrogen(),
                    "phosphorus", request.getPhosphorus(),
                    "potassium", request.getPotassium(),
                    "rainfall", request.getRainfall(),
                    "temperature", request.getTemperature(),
                    "irrigationType", request.getIrrigationType().name(),
                    "fertilizerUsageKgPerAcre", request.getFertilizerUsageKgPerAcre() != null
                            ? request.getFertilizerUsageKgPerAcre() : 0.0
            );
            YieldPredictionAiResult response = restClient.post()
                    .uri(baseUrl + "/ai/yield-prediction")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(payload)
                    .retrieve()
                    .body(YieldPredictionAiResult.class);
            return Optional.ofNullable(response);
        } catch (RestClientException ex) {
            log.warn("Python AI yield prediction service unavailable, falling back to baseline heuristic: {}",
                    ex.getMessage());
            return Optional.empty();
        }
    }

    @Override
    public DiseaseDetectionAiResult detectDisease(Path imagePath, String cropName) {
        if (!isConfigured()) {
            throw new ServiceUnavailableException(
                    "Plant disease AI detection service is not configured or currently unavailable.");
        }
        try {
            MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
            body.add("image", new FileSystemResource(imagePath));
            if (cropName != null && !cropName.isBlank()) {
                body.add("cropName", cropName.trim());
            }
            DiseaseDetectionAiResult response = restClient.post()
                    .uri(baseUrl + "/ai/disease-detection")
                    .contentType(MediaType.MULTIPART_FORM_DATA)
                    .body(body)
                    .retrieve()
                    .body(DiseaseDetectionAiResult.class);
            if (response == null || response.diseaseName() == null) {
                throw new ServiceUnavailableException(
                        "Plant disease AI detection service returned an empty response.");
            }
            return response;
        } catch (RestClientException ex) {
            log.warn("Python AI disease detection service failed: {}", ex.getMessage());
            throw new ServiceUnavailableException(
                    "Plant disease AI detection service is currently unavailable. Please try again later.");
        }
    }

    @Override
    public RiceDiseasePredictionResponse predictRiceDisease(byte[] imageBytes, String fileName, String contentType) {
        if (imageBytes == null || imageBytes.length == 0) {
            throw new BadRequestException("Rice leaf image file is required");
        }
        if (!isRiceDiseaseConfigured()) {
            throw new ServiceUnavailableException(
                    "Rice leaf disease AI service is not configured or currently unavailable.");
        }

        String safeFileName = sanitizeFileName(fileName);
        MediaType partMediaType = parseImageMediaType(contentType);

        ByteArrayResource imageResource = new ByteArrayResource(imageBytes) {
            @Override
            public String getFilename() {
                return safeFileName;
            }
        };
        HttpHeaders partHeaders = new HttpHeaders();
        partHeaders.setContentType(partMediaType);
        HttpEntity<ByteArrayResource> filePart = new HttpEntity<>(imageResource, partHeaders);

        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        body.add("file", filePart);

        try {
            JsonNode root = riceDiseaseRestClient.post()
                    .uri(riceDiseaseBaseUrl + "/api/v1/rice-disease/predict")
                    .contentType(MediaType.MULTIPART_FORM_DATA)
                    .body(body)
                    .retrieve()
                    .body(JsonNode.class);
            return parseRicePredictionResponse(root);
        } catch (HttpClientErrorException ex) {
            int code = ex.getStatusCode().value();
            log.warn("Rice disease Python AI rejected upload with HTTP {}", code);
            if (code == 400 || code == 413 || code == 415) {
                throw new BadRequestException(extractPythonErrorMessage(
                        ex.getResponseBodyAsString(),
                        "Uploaded rice leaf image is invalid or unsupported."));
            }
            throw new ServiceUnavailableException(
                    "Rice leaf disease AI service returned an unexpected client error.");
        } catch (HttpServerErrorException ex) {
            int code = ex.getStatusCode().value();
            log.warn("Rice disease Python AI returned server error HTTP {}", code);
            String fallback = code == 503
                    ? "Rice leaf disease AI model is currently unavailable. Please try again later."
                    : "Rice leaf disease AI service failed to process the image. Please try again later.";
            throw new ServiceUnavailableException(
                    extractPythonErrorMessage(ex.getResponseBodyAsString(), fallback));
        } catch (ResourceAccessException ex) {
            log.warn("Rice disease Python AI service unreachable or timed out: {}", ex.getMessage());
            throw new ServiceUnavailableException(
                    "Rice leaf disease AI service is unreachable or timed out. Please try again later.");
        } catch (RestClientException | HttpMessageConversionException | JacksonException ex) {
            log.warn("Rice disease Python AI returned an unexpected response: {}", ex.getMessage());
            throw new ServiceUnavailableException(
                    "Rice leaf disease AI service returned an unexpected response.");
        }
    }

    private RiceDiseasePredictionResponse parseRicePredictionResponse(JsonNode root) {
        if (root == null || !root.isObject()) {
            throw new ServiceUnavailableException("Rice leaf disease AI service returned an empty response.");
        }
        JsonNode successNode = root.get("success");
        if (successNode == null || !successNode.isBoolean() || !successNode.asBoolean()) {
            throw new ServiceUnavailableException("Rice leaf disease AI service returned an unsuccessful response.");
        }
        String predictedDisease = root.path("predicted_disease").asString("").trim();
        JsonNode confidenceNode = root.get("confidence");
        JsonNode top3Node = root.get("top_3_predictions");
        String modelVersion = root.path("model_version").asString("").trim();
        JsonNode warningNode = root.get("warning");

        if (predictedDisease.isEmpty()
                || confidenceNode == null || !confidenceNode.isNumber()
                || top3Node == null || !top3Node.isArray() || top3Node.isEmpty()
                || modelVersion.isEmpty()
                || warningNode == null || warningNode.isNull()) {
            throw new ServiceUnavailableException(
                    "Rice leaf disease AI service returned an incomplete or unexpected response.");
        }

        double confidence = confidenceNode.asDouble();
        if (!Double.isFinite(confidence) || confidence < 0.0 || confidence > 1.0) {
            throw new ServiceUnavailableException(
                    "Rice leaf disease AI service returned an invalid confidence score.");
        }

        List<DiseaseCandidate> top3Predictions = new ArrayList<>();
        for (JsonNode item : top3Node) {
            String candidateDisease = item.path("disease").asString("").trim();
            JsonNode candidateConfidenceNode = item.get("confidence");
            if (candidateDisease.isEmpty()
                    || candidateConfidenceNode == null
                    || !candidateConfidenceNode.isNumber()) {
                throw new ServiceUnavailableException(
                        "Rice leaf disease AI service returned invalid prediction candidates.");
            }
            double candidateConfidence = candidateConfidenceNode.asDouble();
            if (!Double.isFinite(candidateConfidence) || candidateConfidence < 0.0 || candidateConfidence > 1.0) {
                throw new ServiceUnavailableException(
                        "Rice leaf disease AI service returned an invalid candidate confidence score.");
            }
            top3Predictions.add(new DiseaseCandidate(candidateDisease, candidateConfidence));
        }

        String warning = warningNode.asString("").trim();
        return new RiceDiseasePredictionResponse(
                true,
                predictedDisease,
                confidence,
                top3Predictions,
                modelVersion,
                warning
        );
    }

    private String extractPythonErrorMessage(String responseBody, String fallback) {
        if (responseBody == null || responseBody.isBlank()) {
            return fallback;
        }
        try {
            JsonNode errorRoot = JSON.readTree(responseBody);
            String message = errorRoot.path("error").path("message").asString("").trim();
            if (!message.isEmpty()) {
                return message;
            }
        } catch (JacksonException ignored) {
            // Non-JSON upstream error body; keep generic safe fallback message.
        }
        return fallback;
    }

    private MediaType parseImageMediaType(String contentType) {
        if (contentType == null || contentType.isBlank()) {
            return MediaType.IMAGE_JPEG;
        }
        try {
            return MediaType.parseMediaType(contentType);
        } catch (IllegalArgumentException ex) {
            return MediaType.IMAGE_JPEG;
        }
    }

    private String sanitizeFileName(String fileName) {
        if (fileName == null || fileName.isBlank()) {
            return "leaf.jpg";
        }
        String base = Paths.get(fileName.trim()).getFileName().toString().replaceAll("[^A-Za-z0-9._-]", "_");
        return base.isBlank() ? "leaf.jpg" : base;
    }

    private boolean isConfigured() {
        return aiEnabled && !baseUrl.isBlank();
    }

    private boolean isRiceDiseaseConfigured() {
        return riceDiseaseAiEnabled && !riceDiseaseBaseUrl.isBlank();
    }

    private static String normalizeUrl(String url) {
        return url == null ? "" : url.trim().replaceAll("/+$", "");
    }

    private record CropRecommendationAiPayload(List<CropRecommendationResponse.RecommendedCropItem> recommendations) {
    }
}
