package com.softcode.backend.submission;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.softcode.backend.ai.AiExplanationService;
import com.softcode.backend.ai.ExplanationResponse;
import com.softcode.backend.analysis.ArchitectureDocument;
import com.softcode.backend.analysis.StaticAnalysisService;
import com.softcode.backend.model.AnalysisRun;
import com.softcode.backend.model.Challenge;
import com.softcode.backend.model.User;
import com.softcode.backend.repository.AnalysisRunRepository;
import com.softcode.backend.rules.ArchitectureModel;
import com.softcode.backend.rules.CodeRuleEvaluator;
import com.softcode.backend.rules.DesignModel;
import com.softcode.backend.rules.DesignRuleEvaluator;
import com.softcode.backend.rules.EvaluationResult;
import com.softcode.backend.rules.Finding;

import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

@Service
public class AnalysisService {

    static final long MAX_ZIP_BYTES = 10L * 1024 * 1024; // 10 MB
    private static final long MAX_EXTRACTED_BYTES = 50L * 1024 * 1024; // 50 MB zip-bomb guard

    private final AnalysisRunRepository analysisRunRepository;
    private final AiExplanationService aiExplanationService;
    private final StaticAnalysisService staticAnalysisService;
    private final CodeRuleEvaluator codeRuleEvaluator = new CodeRuleEvaluator();
    private final DesignRuleEvaluator designRuleEvaluator = new DesignRuleEvaluator();
    private final ObjectMapper objectMapper = new ObjectMapper();

    public AnalysisService(
            AnalysisRunRepository analysisRunRepository,
            AiExplanationService aiExplanationService,
            StaticAnalysisService staticAnalysisService) {
        this.analysisRunRepository = analysisRunRepository;
        this.aiExplanationService = aiExplanationService;
        this.staticAnalysisService = staticAnalysisService;
    }

    public AnalysisRunResponse submitCodeAnalysis(User user, Challenge challenge, MultipartFile file) {
        validateZipUpload(file);
        Instant startedAt = Instant.now();
        String originalFilename = file.getOriginalFilename() == null ? "submission.zip" : file.getOriginalFilename();
        String projectName = stripZipExtension(originalFilename);

        Path tempDir = null;
        try {
            tempDir = Files.createTempDirectory("softcode-upload-");
            extractZipSafely(file, tempDir);

            ArchitectureDocument document = staticAnalysisService.analyzeProject(projectName, tempDir);
            String architectureJson = staticAnalysisService.toJson(document);
            ArchitectureModel model = objectMapper.readValue(architectureJson, ArchitectureModel.class);
            EvaluationResult result = codeRuleEvaluator.evaluateAll(model);

            return saveCompletedRun(user, challenge, "CODE", originalFilename, startedAt, result);
        } catch (IllegalArgumentException ex) {
            throw ex;
        } catch (IOException ex) {
            throw new IllegalArgumentException("Uploaded file is not a valid ZIP archive.");
        } finally {
            deleteRecursively(tempDir);
        }
    }

    public AnalysisRunResponse submitDesignAnalysis(User user, Challenge challenge, DesignRequest request) {
        Instant startedAt = Instant.now();
        DesignModel model = new DesignModel(
                request.nodes().stream()
                        .map(n -> new DesignModel.Node(n.id(), n.type()))
                        .toList(),
                request.edges().stream()
                        .map(e -> new DesignModel.Edge(e.source(), e.target()))
                        .toList());

        EvaluationResult result = designRuleEvaluator.evaluateAll(model);
        return saveCompletedRun(user, challenge, "DESIGN", "canvas-design", startedAt, result);
    }

    public AnalysisRunResponse getRun(User user, UUID runId) {
        AnalysisRun run = findOwnedRun(user, runId);
        return run == null ? null : AnalysisRunResponse.from(run);
    }

    public FindingsListResponse getFindings(User user, UUID runId) {
        AnalysisRun run = findOwnedRun(user, runId);
        if (run == null) {
            return null;
        }
        List<Finding> findings = readFindings(run);
        return new FindingsListResponse(findings.size(), findings);
    }

    public ExplanationResponse explainFinding(User user, UUID runId, UUID findingId) {
        AnalysisRun run = findOwnedRun(user, runId);
        if (run == null) {
            return null;
        }
        Finding finding = readFindings(run).stream()
                .filter(f -> findingId.equals(f.id()))
                .findFirst()
                .orElse(null);
        if (finding == null) {
            return null;
        }
        return aiExplanationService.explain(finding);
    }

    public boolean existsOwnedRun(User user, UUID runId) {
        return analysisRunRepository.findByRunIdAndUser_UserId(runId, user.getUserId()).isPresent();
    }

    private AnalysisRun findOwnedRun(User user, UUID runId) {
        return analysisRunRepository.findByRunIdAndUser_UserId(runId, user.getUserId()).orElse(null);
    }

    private AnalysisRunResponse saveCompletedRun(
            User user,
            Challenge challenge,
            String type,
            String submissionName,
            Instant startedAt,
            EvaluationResult result) {
        AnalysisRun run = new AnalysisRun();
        run.setUser(user);
        run.setChallenge(challenge);
        run.setType(type);
        run.setStatus("COMPLETED");
        run.setStartedAt(startedAt);
        run.setCompletedAt(Instant.now());
        run.setFailureMessage(null);
        run.setScore(result.score());
        run.setPassCount(result.summary().pass());
        run.setConcernCount(result.summary().concern());
        run.setUnknownCount(result.summary().unknown());
        run.setFindingsJson(objectMapper.writeValueAsString(result.findings()));
        run.setSubmissionName(submissionName);

        AnalysisRun saved = analysisRunRepository.save(run);
        return AnalysisRunResponse.from(saved);
    }

    private List<Finding> readFindings(AnalysisRun run) {
        return objectMapper.readValue(run.getFindingsJson(), new TypeReference<List<Finding>>() {
        });
    }

    private static void validateZipUpload(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Please upload a non-empty .zip file.");
        }
        if (file.getSize() > MAX_ZIP_BYTES) {
            throw new IllegalArgumentException("Uploaded ZIP exceeds the 10 MB limit.");
        }
        String name = file.getOriginalFilename();
        if (name == null || !name.toLowerCase(Locale.ROOT).endsWith(".zip")) {
            throw new IllegalArgumentException("Only .zip files are supported.");
        }
    }

    private static void extractZipSafely(MultipartFile file, Path targetDir) throws IOException {
        Path normalizedRoot = targetDir.toAbsolutePath().normalize();
        long totalBytes = 0;
        int entryCount = 0;
        byte[] buffer = new byte[8192];

        try (InputStream is = file.getInputStream(); ZipInputStream zis = new ZipInputStream(is)) {
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                entryCount++;
                Path resolved = normalizedRoot.resolve(entry.getName()).normalize();
                if (!resolved.startsWith(normalizedRoot)) {
                    throw new IllegalArgumentException("ZIP contains invalid path entry.");
                }
                if (entry.isDirectory()) {
                    Files.createDirectories(resolved);
                } else {
                    Files.createDirectories(resolved.getParent());
                    try (var out = Files.newOutputStream(resolved)) {
                        int read;
                        while ((read = zis.read(buffer)) != -1) {
                            totalBytes += read;
                            if (totalBytes > MAX_EXTRACTED_BYTES) {
                                throw new IllegalArgumentException("Extracted ZIP contents exceed size limit.");
                            }
                            out.write(buffer, 0, read);
                        }
                    }
                }
                zis.closeEntry();
            }
        }

        if (entryCount == 0) {
            throw new IllegalArgumentException("Uploaded file is not a valid ZIP archive.");
        }
    }

    private static String stripZipExtension(String filename) {
        String lower = filename.toLowerCase(Locale.ROOT);
        return lower.endsWith(".zip") ? filename.substring(0, filename.length() - 4) : filename;
    }

    private static void deleteRecursively(Path dir) {
        if (dir == null || !Files.exists(dir)) {
            return;
        }
        try (Stream<Path> walk = Files.walk(dir)) {
            walk.sorted(Comparator.reverseOrder()).forEach(path -> {
                try {
                    Files.deleteIfExists(path);
                } catch (IOException ignored) {
                    // Best-effort temp cleanup
                }
            });
        } catch (IOException ignored) {
            // Best-effort temp cleanup
        }
    }
}
