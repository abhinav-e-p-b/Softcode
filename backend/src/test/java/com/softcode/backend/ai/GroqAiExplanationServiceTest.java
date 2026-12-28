package com.softcode.backend.ai;

import com.softcode.backend.ai.ExplanationResponse.Source;
import com.softcode.backend.rules.Finding;
import com.softcode.backend.rules.Finding.Certainty;
import com.softcode.backend.rules.Finding.FindingEvidence;
import com.softcode.backend.rules.Finding.FindingStatus;
import com.softcode.backend.rules.Finding.Severity;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class GroqAiExplanationServiceTest {

    private final StubAiExplanationService fallback = new StubAiExplanationService();
    private HttpServer server;

    @AfterEach
    void tearDown() {
        if (server != null) {
            server.stop(0);
        }
    }

    @Test
    void fallsBackToStubWhenApiKeyIsBlank() {
        GroqAiExplanationService service = new GroqAiExplanationService(
                fallback, "https://api.groq.com/openai/v1", "   ", "openai/gpt-oss-20b", 5);
        Finding finding = sampleArch02Finding();

        ExplanationResponse response = service.explain(finding);

        assertEquals(finding.id(), response.findingId());
        assertEquals(Source.STUB, response.source());
        assertFalse(response.explanation().isBlank());
    }

    @Test
    void returnsAiResponseWhenGroqReturnsValidJson() throws IOException {
        String body = """
                {
                  "choices": [
                    {
                      "message": {
                        "content": "{\\"explanation\\":\\"Controllers should delegate to services.\\",\\"recommendation\\":\\"Inject TaskService into TaskController.\\"}"
                      }
                    }
                  ]
                }
                """;
        String baseUrl = startMockServer(200, body);
        GroqAiExplanationService service = new GroqAiExplanationService(
                fallback, baseUrl, "test-key", "openai/gpt-oss-20b", 5);
        Finding finding = sampleArch02Finding();

        ExplanationResponse response = service.explain(finding);

        assertEquals(finding.id(), response.findingId());
        assertEquals(Source.AI, response.source());
        assertEquals("Controllers should delegate to services.", response.explanation());
        assertEquals("Inject TaskService into TaskController.", response.recommendation());
    }

    @Test
    void fallsBackToStubWhenGroqReturnsHttpError() throws IOException {
        String baseUrl = startMockServer(500, "{\"error\":\"server error\"}");
        GroqAiExplanationService service = new GroqAiExplanationService(
                fallback, baseUrl, "test-key", "openai/gpt-oss-20b", 5);
        Finding finding = sampleArch02Finding();

        ExplanationResponse response = service.explain(finding);

        assertEquals(finding.id(), response.findingId());
        assertEquals(Source.STUB, response.source());
    }

    @Test
    void fallsBackToStubWhenGroqReturnsIncompleteJson() throws IOException {
        String body = """
                {
                  "choices": [
                    {
                      "message": {
                        "content": "{\\"explanation\\":\\"Only explanation, missing recommendation.\\"}"
                      }
                    }
                  ]
                }
                """;
        String baseUrl = startMockServer(200, body);
        GroqAiExplanationService service = new GroqAiExplanationService(
                fallback, baseUrl, "test-key", "openai/gpt-oss-20b", 5);
        Finding finding = sampleArch02Finding();

        ExplanationResponse response = service.explain(finding);

        assertEquals(finding.id(), response.findingId());
        assertEquals(Source.STUB, response.source());
    }

    @Test
    void cachesSuccessfulAiResponsePerFindingId() throws IOException {
        AtomicInteger callCount = new AtomicInteger(0);
        String body = """
                {
                  "choices": [
                    {
                      "message": {
                        "content": "{\\"explanation\\":\\"Cached explanation.\\",\\"recommendation\\":\\"Cached recommendation.\\"}"
                      }
                    }
                  ]
                }
                """;
        server = HttpServer.create(new InetSocketAddress(0), 0);
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        server.createContext("/chat/completions", exchange -> {
            callCount.incrementAndGet();
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, bytes.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(bytes);
            }
        });
        server.start();
        String baseUrl = "http://localhost:" + server.getAddress().getPort();

        GroqAiExplanationService service = new GroqAiExplanationService(
                fallback, baseUrl, "test-key", "openai/gpt-oss-20b", 5);
        Finding finding = sampleArch02Finding();

        ExplanationResponse first = service.explain(finding);
        ExplanationResponse second = service.explain(finding);

        assertEquals(1, callCount.get());
        assertEquals(Source.AI, first.source());
        assertEquals(first, second);
    }

    private String startMockServer(int statusCode, String responseBody) throws IOException {
        server = HttpServer.create(new InetSocketAddress(0), 0);
        byte[] bytes = responseBody.getBytes(StandardCharsets.UTF_8);
        server.createContext("/chat/completions", exchange -> {
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(statusCode, bytes.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(bytes);
            }
        });
        server.start();
        return "http://localhost:" + server.getAddress().getPort();
    }

    private static Finding sampleArch02Finding() {
        return new Finding(
                UUID.fromString("ffffffff-0000-4000-8000-000000000002"),
                "ARCH-02",
                "No direct controller-to-repository dependency",
                FindingStatus.CONCERN,
                Severity.HIGH,
                Certainty.OBSERVED,
                "TaskController uses TaskRepository without going through a service.",
                List.of(FindingEvidence.code("TaskController.java", 14, 14, "Field TaskRepository"))
        );
    }
}
