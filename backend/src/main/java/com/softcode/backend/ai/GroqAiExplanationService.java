package com.softcode.backend.ai;

import com.softcode.backend.ai.ExplanationResponse.Source;
import com.softcode.backend.rules.Finding;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Service;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * {@link AiExplanationService} backed by Groq's OpenAI-compatible {@code /chat/completions} endpoint.
 * <p>
 * Safely falls back to {@link StubAiExplanationService} (returning {@code source = STUB}) when no API key
 * is configured, when the request fails or times out, or when the model returns invalid JSON.
 */
@Primary
@Service
public class GroqAiExplanationService implements AiExplanationService {

    private static final Logger log = LoggerFactory.getLogger(GroqAiExplanationService.class);

    private static final String SYSTEM_PROMPT = """
            You explain software design findings to a student.
            Use only the facts supplied.
            Do not invent files, classes, numbers, or scores.
            Do not claim anything is proven beyond the finding.
            Reply only with valid JSON matching this schema:
            {"explanation": "...", "recommendation": "..."}
            """;

    private final StubAiExplanationService fallbackService;
    private final String baseUrl;
    private final String apiKey;
    private final String model;
    private final Duration timeout;
    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;
    private final Map<UUID, ExplanationResponse> aiResponseCache = new ConcurrentHashMap<>();

    public GroqAiExplanationService(
            StubAiExplanationService fallbackService,
            @Value("${softcode.ai.base-url:https://api.groq.com/openai/v1}") String baseUrl,
            @Value("${softcode.ai.api-key:}") String apiKey,
            @Value("${softcode.ai.model:openai/gpt-oss-20b}") String model,
            @Value("${softcode.ai.timeout-seconds:20}") int timeoutSeconds) {
        this.fallbackService = fallbackService;
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        this.apiKey = apiKey == null ? "" : apiKey.trim();
        this.model = model;
        this.timeout = Duration.ofSeconds(Math.max(1, timeoutSeconds));
        this.httpClient = HttpClient.newBuilder().connectTimeout(this.timeout).build();
        this.objectMapper = new ObjectMapper();
    }

    @Override
    public ExplanationResponse explain(Finding finding) {
        if (finding.id() != null) {
            ExplanationResponse cached = aiResponseCache.get(finding.id());
            if (cached != null) {
                return cached;
            }
        }

        if (apiKey.isEmpty()) {
            log.debug("GROQ_API_KEY is not configured; returning STUB explanation for {}", finding.ruleId());
            return fallbackService.explain(finding);
        }

        try {
            String requestBody = buildRequestBody(finding);
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(baseUrl + "/chat/completions"))
                    .timeout(timeout)
                    .header("Authorization", "Bearer " + apiKey)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                log.warn("Groq API returned HTTP {} for {}; falling back to STUB", response.statusCode(), finding.ruleId());
                return fallbackService.explain(finding);
            }

            ExplanationResponse parsed = parseResponse(finding, response.body());
            if (parsed.source() == Source.AI && finding.id() != null) {
                aiResponseCache.put(finding.id(), parsed);
            }
            return parsed;
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            log.warn("Groq API call interrupted for {}; falling back to STUB", finding.ruleId());
            return fallbackService.explain(finding);
        } catch (Exception ex) {
            log.warn("Groq API call failed for {} ({}); falling back to STUB", finding.ruleId(), ex.getMessage());
            return fallbackService.explain(finding);
        }
    }

    private String buildRequestBody(Finding finding) {
        Map<String, Object> findingFacts = new LinkedHashMap<>();
        findingFacts.put("ruleId", finding.ruleId());
        findingFacts.put("title", finding.title());
        findingFacts.put("status", finding.status());
        findingFacts.put("severity", finding.severity());
        findingFacts.put("message", finding.message());
        findingFacts.put("evidence", finding.evidence());

        String userPrompt = "Explain why this matters and how to fix it in two or three sentences.\n\n"
                + objectMapper.writeValueAsString(findingFacts);

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("model", model);
        payload.put("temperature", 0.2);
        payload.put("response_format", Map.of("type", "json_object"));
        payload.put("messages", List.of(
                Map.of("role", "system", "content", SYSTEM_PROMPT),
                Map.of("role", "user", "content", userPrompt)
        ));
        return objectMapper.writeValueAsString(payload);
    }

    private ExplanationResponse parseResponse(Finding finding, String responseBody) {
        JsonNode root = objectMapper.readTree(responseBody);
        String content = root.path("choices").path(0).path("message").path("content").asString("");
        if (content.isBlank()) {
            log.warn("Groq API returned empty content for {}; falling back to STUB", finding.ruleId());
            return fallbackService.explain(finding);
        }

        JsonNode parsed = objectMapper.readTree(content);
        String explanation = parsed.path("explanation").asString("").trim();
        String recommendation = parsed.path("recommendation").asString("").trim();
        if (explanation.isEmpty() || recommendation.isEmpty()) {
            log.warn("Groq API JSON missing required fields for {}; falling back to STUB", finding.ruleId());
            return fallbackService.explain(finding);
        }

        return new ExplanationResponse(finding.id(), explanation, recommendation, Source.AI);
    }
}
