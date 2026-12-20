package com.krishinova.backend.service.provider;

import com.krishinova.backend.config.GovernmentMandiProperties;
import com.krishinova.backend.dto.response.MandiPriceDto;
import com.krishinova.backend.exception.RateLimitException;
import com.krishinova.backend.exception.ServiceUnavailableException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.converter.HttpMessageConversionException;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.util.UriComponentsBuilder;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;

import java.math.BigDecimal;
import java.net.SocketTimeoutException;
import java.net.URI;
import java.net.http.HttpTimeoutException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Integrates with the official Government of India Data.gov.in / AGMARKNET daily mandi dataset.
 */
@Component
public class GovernmentMandiProvider {

    public static final String OFFICIAL_DATASET_NAME =
            "Current Daily Price of Various Commodities from Various Markets (Mandi)";
    public static final String OFFICIAL_RESOURCE_ID = GovernmentMandiProperties.DEFAULT_RESOURCE_ID;
    public static final String OFFICIAL_SOURCE = "data.gov.in (AGMARKNET)";

    private static final Logger log = LoggerFactory.getLogger(GovernmentMandiProvider.class);
    private static final DateTimeFormatter AGMARKNET_DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final List<DateTimeFormatter> SUPPORTED_DATE_FORMATS = List.of(
            AGMARKNET_DATE_FORMAT,
            DateTimeFormatter.ofPattern("dd-MM-yyyy"),
            DateTimeFormatter.ISO_LOCAL_DATE
    );
    private static final Pattern API_KEY_PATTERN = Pattern.compile("(?i)(api-key=)[^&\\s\"']+");

    private final RestClient restClient;
    private final GovernmentMandiProperties properties;

    public GovernmentMandiProvider(
            RestClient governmentMandiRestClient,
            String apiKey,
            String resourceId,
            String baseUrl) {
        this(governmentMandiRestClient, buildProperties(apiKey, resourceId, baseUrl));
    }

    @Autowired
    public GovernmentMandiProvider(
            @Qualifier("governmentMandiRestClient") RestClient governmentMandiRestClient,
            GovernmentMandiProperties properties) {
        this.restClient = governmentMandiRestClient;
        this.properties = properties;
    }

    private static GovernmentMandiProperties buildProperties(String apiKey, String resourceId, String baseUrl) {
        GovernmentMandiProperties props = new GovernmentMandiProperties();
        props.setApiKey(apiKey);
        props.setResourceId(resourceId);
        props.setBaseUrl(baseUrl);
        return props;
    }

    public boolean isConfigured() {
        return properties.isConfigured();
    }

    public boolean isApiKeyConfigured() {
        return properties.isApiKeyConfigured();
    }

    public String getConfigurationIssueMessage() {
        return properties.getConfigurationIssueMessage();
    }

    public String getResourceId() {
        return properties.getTrimmedResourceId();
    }

    public String getBaseUrl() {
        return properties.getTrimmedBaseUrl();
    }

    public String getDatasetName() {
        return OFFICIAL_DATASET_NAME;
    }

    public GovernmentMandiFetchResult fetchRecords(
            String state,
            String district,
            String market,
            String commodity,
            LocalDate exactArrivalDate,
            int offset,
            int limit) {
        if (!isConfigured()) {
            throw new ServiceUnavailableException(properties.getConfigurationIssueMessage());
        }

        String apiKey = properties.getTrimmedApiKey();
        String resourceId = properties.getTrimmedResourceId();
        String baseUrl = properties.getTrimmedBaseUrl();

        UriComponentsBuilder builder = UriComponentsBuilder
                .fromUriString(baseUrl + "/" + resourceId)
                .queryParam("api-key", apiKey)
                .queryParam("format", "json")
                .queryParam("offset", Math.max(0, offset))
                .queryParam("limit", Math.min(Math.max(1, limit), 1000));

        appendFilter(builder, "filters[state]", state);
        appendFilter(builder, "filters[district]", district);
        appendFilter(builder, "filters[market]", market);
        appendFilter(builder, "filters[commodity]", commodity);
        if (exactArrivalDate != null) {
            builder.queryParam("filters[arrival_date]", exactArrivalDate.format(AGMARKNET_DATE_FORMAT));
        }

        URI uri = builder.build().encode().toUri();

        try {
            JsonNode root = restClient.get()
                    .uri(uri)
                    .retrieve()
                    .body(JsonNode.class);
            return parseResponse(root, resourceId);
        } catch (HttpClientErrorException ex) {
            int code = ex.getStatusCode().value();
            log.warn("Government Mandi API returned client status HTTP {}", code);
            if (code == 429) {
                throw new RateLimitException(
                        "Government Mandi API rate limit exceeded. Please wait a moment and try again.");
            }
            if (code == 401 || code == 403) {
                throw new ServiceUnavailableException(
                        "Government Mandi API rejected the configured MANDI_API_KEY (upstream authentication failed). Verify your Data.gov.in API key.");
            }
            throw new ServiceUnavailableException(
                    "Official Government Mandi API could not process the request (HTTP " + code + ").");
        } catch (HttpServerErrorException ex) {
            int code = ex.getStatusCode().value();
            log.warn("Government Mandi API returned server error HTTP {}", code);
            throw new ServiceUnavailableException(
                    "Official Government Mandi API is currently unavailable (upstream HTTP " + code + "). Please try again later.");
        } catch (ResourceAccessException ex) {
            log.warn("Government Mandi API request failed: {}", sanitizeLogMessage(ex.getMessage()));
            if (isTimeoutException(ex)) {
                throw new ServiceUnavailableException(
                        "Official Government Mandi API timed out while waiting for a response. Please try again shortly.");
            }
            throw new ServiceUnavailableException(
                    "Official Government Mandi API is unreachable. Check internet connectivity or try again later.");
        } catch (RestClientException | HttpMessageConversionException | JacksonException ex) {
            log.warn("Government Mandi API response parse error: {}", sanitizeLogMessage(ex.getMessage()));
            throw new ServiceUnavailableException(
                    "Official Government Mandi API returned an unexpected response.");
        }
    }

    private GovernmentMandiFetchResult parseResponse(JsonNode root, String resourceId) {
        if (root == null || !root.isObject()) {
            throw new ServiceUnavailableException("Government Mandi API returned an empty response.");
        }
        String status = root.path("status").asString("").trim();
        String upstreamMsg = root.path("message").asString("").trim();
        if ("error".equalsIgnoreCase(status) || (root.has("error") && !root.get("error").isNull())) {
            if (isAuthMessage(upstreamMsg) || isAuthMessage(root.path("error").asString(""))) {
                throw new ServiceUnavailableException(
                        "Government Mandi API rejected the configured MANDI_API_KEY. Verify your Data.gov.in API key.");
            }
            throw new ServiceUnavailableException("Government Mandi API returned an error response.");
        }
        JsonNode recordsNode = root.get("records");
        if (recordsNode == null || !recordsNode.isArray()) {
            if (isAuthMessage(upstreamMsg)) {
                throw new ServiceUnavailableException(
                        "Government Mandi API rejected the configured MANDI_API_KEY. Verify your Data.gov.in API key.");
            }
            throw new ServiceUnavailableException("Government Mandi API returned an incomplete payload.");
        }

        boolean datasetConfirmsQuintal = OFFICIAL_RESOURCE_ID.equalsIgnoreCase(resourceId)
                || root.path("title").asString("").toLowerCase(Locale.ROOT).contains("current daily price")
                || root.path("desc").asString("").toLowerCase(Locale.ROOT).contains("quintal");

        List<MandiPriceDto> items = new ArrayList<>();
        for (JsonNode record : recordsNode) {
            if (!record.isObject()) {
                continue;
            }
            String rawArrival = text(record, "arrival_date");
            LocalDate parsedDate = parseDate(rawArrival);
            String recordUnit = text(record, "unit", "price_unit");
            String confirmedUnit = resolvePriceUnit(recordUnit, datasetConfirmsQuintal);

            items.add(new MandiPriceDto(
                    text(record, "state"),
                    text(record, "district"),
                    text(record, "market"),
                    text(record, "commodity"),
                    text(record, "variety"),
                    text(record, "grade"),
                    parsedDate,
                    rawArrival,
                    parseDecimal(record.get("min_price")),
                    parseDecimal(record.get("max_price")),
                    parseDecimal(record.get("modal_price")),
                    confirmedUnit,
                    OFFICIAL_SOURCE
            ));
        }

        long total = root.path("total").isNumber()
                ? root.path("total").asLong()
                : items.size();

        return new GovernmentMandiFetchResult(items, Math.max(total, items.size()));
    }

    private boolean isTimeoutException(Throwable ex) {
        Throwable cursor = ex;
        while (cursor != null) {
            if (cursor instanceof SocketTimeoutException || cursor instanceof HttpTimeoutException) {
                return true;
            }
            String msg = cursor.getMessage();
            if (msg != null && msg.toLowerCase(Locale.ROOT).contains("timed out")) {
                return true;
            }
            cursor = cursor.getCause();
        }
        return false;
    }

    private boolean isAuthMessage(String text) {
        if (text == null || text.isBlank()) {
            return false;
        }
        String lower = text.toLowerCase(Locale.ROOT);
        return lower.contains("api key")
                || lower.contains("api-key")
                || lower.contains("unauthorized")
                || lower.contains("forbidden")
                || lower.contains("invalid key");
    }

    private String resolvePriceUnit(String recordUnit, boolean datasetConfirmsQuintal) {
        if (!recordUnit.isEmpty()) {
            String lower = recordUnit.toLowerCase(Locale.ROOT);
            if (lower.contains("quintal")) {
                return "INR/QUINTAL";
            }
            return recordUnit;
        }
        return datasetConfirmsQuintal ? "INR/QUINTAL" : null;
    }

    private void appendFilter(UriComponentsBuilder builder, String paramName, String value) {
        if (value != null && !value.isBlank()) {
            builder.queryParam(paramName, value.trim());
        }
    }

    private String text(JsonNode node, String... keys) {
        for (String key : keys) {
            JsonNode val = node.get(key);
            if (val != null && !val.isNull()) {
                String str = val.asString("").trim();
                if (!str.isEmpty()) {
                    return str;
                }
            }
        }
        return "";
    }

    private BigDecimal parseDecimal(JsonNode node) {
        if (node == null || node.isNull()) {
            return null;
        }
        String raw = node.isNumber() ? node.decimalValue().toPlainString() : node.asString("").trim();
        if (raw.isEmpty() || "NA".equalsIgnoreCase(raw) || "NR".equalsIgnoreCase(raw) || "-".equals(raw)) {
            return null;
        }
        try {
            return new BigDecimal(raw);
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private LocalDate parseDate(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String clean = value.trim();
        for (DateTimeFormatter formatter : SUPPORTED_DATE_FORMATS) {
            try {
                return LocalDate.parse(clean, formatter);
            } catch (DateTimeParseException ignored) {
                // Try next known AGMARKNET date pattern
            }
        }
        return null;
    }

    private String sanitizeLogMessage(String msg) {
        if (msg == null) {
            return "";
        }
        return API_KEY_PATTERN.matcher(msg).replaceAll("$1***");
    }

    public record GovernmentMandiFetchResult(List<MandiPriceDto> records, long total) {
    }
}
