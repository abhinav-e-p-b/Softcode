package com.softcode.backend.submission;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.jayway.jsonpath.JsonPath;
import com.softcode.backend.model.Challenge;
import com.softcode.backend.model.User;
import com.softcode.backend.repository.AnalysisRunRepository;
import com.softcode.backend.repository.ChallengeRepository;
import com.softcode.backend.repository.UserRepository;
import com.softcode.backend.security.JwtService;

@SpringBootTest
@AutoConfigureMockMvc
class AnalysisControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ChallengeRepository challengeRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AnalysisRunRepository analysisRunRepository;

    @Autowired
    private JwtService jwtService;

    private String ownerToken;
    private String otherToken;
    private Challenge codeChallenge;
    private Challenge designChallenge;

    @BeforeEach
    void setUp() {
        User owner = userRepository.findByEmail("analysis-owner@softcode.dev")
                .orElseGet(() -> {
                    User u = new User("Owner User", "analysis-owner@softcode.dev", "hashed");
                    u.setRole("CANDIDATE");
                    return userRepository.save(u);
                });
        User other = userRepository.findByEmail("analysis-other@softcode.dev")
                .orElseGet(() -> {
                    User u = new User("Other User", "analysis-other@softcode.dev", "hashed");
                    u.setRole("CANDIDATE");
                    return userRepository.save(u);
                });
        ownerToken = "Bearer " + jwtService.generateToken(owner);
        otherToken = "Bearer " + jwtService.generateToken(other);
        codeChallenge = challengeRepository.findByTitle("TaskFlow Layering Review").orElseThrow();
        designChallenge = challengeRepository.findByTitle("Scalable Web Service Design").orElseThrow();
    }

    @Test
    void endpointsRequireAuthentication() throws Exception {
        MockMultipartFile zip = new MockMultipartFile("file", "app.zip", "application/zip", createTaskFlowZip());
        mockMvc.perform(multipart("/api/challenges/{id}/analyses", codeChallenge.getChallengeId()).file(zip))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));

        mockMvc.perform(post("/api/challenges/{id}/designs", designChallenge.getChallengeId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));

        mockMvc.perform(get("/api/analyses/{runId}", UUID.randomUUID()))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    @Test
    void codeZipUploadRunsAnalyzerRulesStubAiAndEnforcesOwnership() throws Exception {
        MockMultipartFile zip = new MockMultipartFile(
                "file",
                "taskflow.zip",
                "application/zip",
                createTaskFlowZip());

        MvcResult createResult = mockMvc.perform(multipart("/api/challenges/{id}/analyses", codeChallenge.getChallengeId())
                        .file(zip)
                        .header(HttpHeaders.AUTHORIZATION, ownerToken))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andExpect(jsonPath("$.challengeId").value(codeChallenge.getChallengeId().toString()))
                .andExpect(jsonPath("$.type").value("CODE"))
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.startedAt").isNotEmpty())
                .andExpect(jsonPath("$.completedAt").isNotEmpty())
                .andExpect(jsonPath("$.score").value(70))
                .andExpect(jsonPath("$.summary.pass").value(1))
                .andExpect(jsonPath("$.summary.concern").value(1))
                .andExpect(jsonPath("$.summary.unknown").value(0))
                .andReturn();

        String runId = JsonPath.read(createResult.getResponse().getContentAsString(), "$.id");
        assertThat(analysisRunRepository.findById(UUID.fromString(runId))).isPresent();

        // Owner can fetch run summary
        mockMvc.perform(get("/api/analyses/{runId}", runId)
                        .header(HttpHeaders.AUTHORIZATION, ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(runId))
                .andExpect(jsonPath("$.score").value(70));

        // Owner can fetch findings
        MvcResult findingsResult = mockMvc.perform(get("/api/analyses/{runId}/findings", runId)
                        .header(HttpHeaders.AUTHORIZATION, ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(2))
                .andExpect(jsonPath("$.items").isArray())
                .andReturn();

        List<String> findingIds = JsonPath.read(
                findingsResult.getResponse().getContentAsString(),
                "$.items[?(@.ruleId == 'ARCH-02')].id");
        String findingId = findingIds.get(0);

        // Owner can get stub AI explanation for a finding
        mockMvc.perform(post("/api/analyses/{runId}/findings/{findingId}/explanation", runId, findingId)
                        .header(HttpHeaders.AUTHORIZATION, ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.findingId").value(findingId))
                .andExpect(jsonPath("$.explanation").isNotEmpty())
                .andExpect(jsonPath("$.recommendation").isNotEmpty())
                .andExpect(jsonPath("$.source").value("STUB"));

        // Another user receives 404 NOT_FOUND for someone else's run
        mockMvc.perform(get("/api/analyses/{runId}", runId)
                        .header(HttpHeaders.AUTHORIZATION, otherToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));

        mockMvc.perform(get("/api/analyses/{runId}/findings", runId)
                        .header(HttpHeaders.AUTHORIZATION, otherToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));

        mockMvc.perform(post("/api/analyses/{runId}/findings/{findingId}/explanation", runId, findingId)
                        .header(HttpHeaders.AUTHORIZATION, otherToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }

    @Test
    void designSubmissionEvaluatesRulesAndReturnsScore() throws Exception {
        String designJson = """
                {
                  "nodes": [
                    { "id": "lb-1", "type": "LOAD_BALANCER" },
                    { "id": "app-1", "type": "APP_INSTANCE" },
                    { "id": "app-2", "type": "APP_INSTANCE" },
                    { "id": "db-1", "type": "DATABASE" }
                  ],
                  "edges": [
                    { "source": "lb-1", "target": "app-1" },
                    { "source": "lb-1", "target": "app-2" },
                    { "source": "app-1", "target": "db-1" },
                    { "source": "app-2", "target": "db-1" }
                  ]
                }
                """;

        MvcResult result = mockMvc.perform(post("/api/challenges/{id}/designs", designChallenge.getChallengeId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(designJson)
                        .header(HttpHeaders.AUTHORIZATION, ownerToken))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.type").value("DESIGN"))
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.score").value(85))
                .andExpect(jsonPath("$.summary.pass").value(1))
                .andExpect(jsonPath("$.summary.concern").value(1))
                .andExpect(jsonPath("$.summary.unknown").value(0))
                .andReturn();

        String runId = JsonPath.read(result.getResponse().getContentAsString(), "$.id");
        mockMvc.perform(get("/api/analyses/{runId}/findings", runId)
                        .header(HttpHeaders.AUTHORIZATION, ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(2));
    }

    @Test
    void analyzesActualTaskFlowSampleProjectUploadedAsZip() throws Exception {
        byte[] zipBytes = zipDirectory(Path.of("..", "samples", "taskflow"));
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "taskflow.zip",
                "application/zip",
                zipBytes
        );

        MvcResult result = mockMvc.perform(multipart("/api/challenges/{id}/analyses", codeChallenge.getChallengeId())
                        .file(file)
                        .header(HttpHeaders.AUTHORIZATION, ownerToken))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.type").value("CODE"))
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.score").value(70))
                .andExpect(jsonPath("$.summary.pass").value(1))
                .andExpect(jsonPath("$.summary.concern").value(1))
                .andExpect(jsonPath("$.summary.unknown").value(0))
                .andReturn();

        String runId = JsonPath.read(result.getResponse().getContentAsString(), "$.id");

        MvcResult findingsResult = mockMvc.perform(get("/api/analyses/{runId}/findings", runId)
                        .header(HttpHeaders.AUTHORIZATION, ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(2))
                .andExpect(jsonPath("$.items[0].ruleId").value("ARCH-01"))
                .andExpect(jsonPath("$.items[0].status").value("PASS"))
                .andExpect(jsonPath("$.items[1].ruleId").value("ARCH-02"))
                .andExpect(jsonPath("$.items[1].status").value("CONCERN"))
                .andExpect(jsonPath("$.items[1].evidence[0].file")
                        .value("src/main/java/com/taskflow/controller/TaskController.java"))
                .andExpect(jsonPath("$.items[1].evidence[0].startLine").value(23))
                .andReturn();

        String arch02Id = JsonPath.read(findingsResult.getResponse().getContentAsString(), "$.items[1].id");
        assertThat(arch02Id).isNotBlank();

        mockMvc.perform(post("/api/analyses/{runId}/findings/{findingId}/explanation", runId, arch02Id)
                        .header(HttpHeaders.AUTHORIZATION, ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.source").value("STUB"));
    }

    @Test
    void validationAndNotFoundErrorsMatchContract() throws Exception {
        MockMultipartFile nonZip = new MockMultipartFile("file", "notes.txt", "text/plain", "hello".getBytes());
        mockMvc.perform(multipart("/api/challenges/{id}/analyses", codeChallenge.getChallengeId())
                        .file(nonZip)
                        .header(HttpHeaders.AUTHORIZATION, ownerToken))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));

        mockMvc.perform(post("/api/challenges/{id}/designs", designChallenge.getChallengeId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nodes\":[],\"edges\":[]}")
                        .header(HttpHeaders.AUTHORIZATION, ownerToken))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.fields").isArray());

        mockMvc.perform(post("/api/challenges/{id}/designs", UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nodes\":[{\"id\":\"lb\",\"type\":\"LOAD_BALANCER\"}],\"edges\":[]}")
                        .header(HttpHeaders.AUTHORIZATION, ownerToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }

    private static byte[] createTaskFlowZip() throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (ZipOutputStream zos = new ZipOutputStream(baos)) {
            addZipEntry(zos, "src/main/java/com/example/taskflow/controller/TaskController.java", """
                    package com.example.taskflow.controller;
                    import org.springframework.web.bind.annotation.RestController;
                    import com.example.taskflow.repository.TaskRepository;

                    @RestController
                    public class TaskController {
                        private final TaskRepository taskRepository;
                        public TaskController(TaskRepository taskRepository) {
                            this.taskRepository = taskRepository;
                        }
                    }
                    """);
            addZipEntry(zos, "src/main/java/com/example/taskflow/repository/TaskRepository.java", """
                    package com.example.taskflow.repository;
                    import org.springframework.stereotype.Repository;

                    @Repository
                    public class TaskRepository {
                    }
                    """);
        }
        return baos.toByteArray();
    }

    private static byte[] zipDirectory(Path root) throws IOException {
        Path normalizedRoot = root.toAbsolutePath().normalize();
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (ZipOutputStream zos = new ZipOutputStream(baos);
             Stream<Path> walk = Files.walk(normalizedRoot)) {
            List<Path> files = walk.filter(Files::isRegularFile).sorted().toList();
            for (Path file : files) {
                String entryName = normalizedRoot.relativize(file).toString().replace('\\', '/');
                zos.putNextEntry(new ZipEntry(entryName));
                Files.copy(file, zos);
                zos.closeEntry();
            }
        }
        return baos.toByteArray();
    }

    private static void addZipEntry(ZipOutputStream zos, String name, String content) throws IOException {
        zos.putNextEntry(new ZipEntry(name));
        zos.write(content.getBytes(StandardCharsets.UTF_8));
        zos.closeEntry();
    }
}
