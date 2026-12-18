package com.krishinova.backend.service.provider;

import com.krishinova.backend.dto.response.MandiPriceResponse;
import com.krishinova.backend.exception.ServiceUnavailableException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.util.UriComponentsBuilder;

import java.time.LocalDate;
import java.util.List;

@Component
public class ExternalMandiDataProvider implements MandiDataProvider {

    private static final Logger log = LoggerFactory.getLogger(ExternalMandiDataProvider.class);

    private final RestClient restClient;
    private final String apiKey;
    private final String baseUrl;

    public ExternalMandiDataProvider(
            RestClient externalRestClient,
            @Value("${app.mandi.api-key:}") String apiKey,
            @Value("${app.mandi.base-url:}") String baseUrl) {
        this.restClient = externalRestClient;
        this.apiKey = apiKey == null ? "" : apiKey.trim();
        this.baseUrl = baseUrl == null ? "" : baseUrl.trim().replaceAll("/+$", "");
    }

    @Override
    public boolean isConfigured() {
        return !apiKey.isBlank() && !baseUrl.isBlank();
    }

    @Override
    public List<MandiPriceResponse> fetchPrices(
            String crop, String state, String district, String market, LocalDate date) {
        if (!isConfigured()) {
            throw new ServiceUnavailableException(
                    "Live Mandi market data provider is not configured. Set MANDI_API_KEY and MANDI_API_URL.");
        }
        try {
            UriComponentsBuilder builder = UriComponentsBuilder.fromUriString(baseUrl + "/prices")
                    .queryParam("apiKey", apiKey);
            if (crop != null && !crop.isBlank()) {
                builder.queryParam("crop", crop.trim());
            }
            if (state != null && !state.isBlank()) {
                builder.queryParam("state", state.trim());
            }
            if (district != null && !district.isBlank()) {
                builder.queryParam("district", district.trim());
            }
            if (market != null && !market.isBlank()) {
                builder.queryParam("market", market.trim());
            }
            if (date != null) {
                builder.queryParam("date", date);
            }
            List<MandiPriceResponse> response = restClient.get()
                    .uri(builder.build().toUriString())
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {
                    });
            return response == null ? List.of() : response;
        } catch (RestClientException ex) {
            log.warn("Mandi provider request failed: {}", ex.getMessage());
            throw new ServiceUnavailableException("Mandi market data provider is currently unavailable.");
        }
    }

    @Override
    public List<String> fetchMarkets(String state, String district) {
        if (!isConfigured()) {
            throw new ServiceUnavailableException(
                    "Live Mandi market data provider is not configured. Set MANDI_API_KEY and MANDI_API_URL.");
        }
        try {
            UriComponentsBuilder builder = UriComponentsBuilder.fromUriString(baseUrl + "/markets")
                    .queryParam("apiKey", apiKey);
            if (state != null && !state.isBlank()) {
                builder.queryParam("state", state.trim());
            }
            if (district != null && !district.isBlank()) {
                builder.queryParam("district", district.trim());
            }
            List<String> response = restClient.get()
                    .uri(builder.build().toUriString())
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {
                    });
            return response == null ? List.of() : response;
        } catch (RestClientException ex) {
            log.warn("Mandi markets provider request failed: {}", ex.getMessage());
            throw new ServiceUnavailableException("Mandi market data provider is currently unavailable.");
        }
    }
}
