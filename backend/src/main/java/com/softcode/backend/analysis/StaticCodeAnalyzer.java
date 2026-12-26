package com.softcode.backend.analysis;

import com.softcode.backend.analysis.JavaSourceExtractor.ExtractionResult;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.SerializationFeature;

import java.io.IOException;
import java.nio.file.Path;

/**
 * Coordinates JavaParser source extraction and Architecture JSON V0 generation.
 */
public class StaticCodeAnalyzer {

    private final JavaSourceExtractor extractor;
    private final ArchitectureJsonBuilder builder;
    private final ObjectMapper objectMapper;

    public StaticCodeAnalyzer() {
        this(new JavaSourceExtractor(), new ArchitectureJsonBuilder());
    }

    public StaticCodeAnalyzer(JavaSourceExtractor extractor, ArchitectureJsonBuilder builder) {
        this.extractor = extractor;
        this.builder = builder;
        this.objectMapper = new ObjectMapper();
    }

    public ArchitectureDocument analyzeProject(String projectName, Path projectRoot) throws IOException {
        ExtractionResult extraction = extractor.extractProject(projectRoot);
        return builder.build(projectName, extraction.types(), extraction.parseErrors());
    }

    public ArchitectureDocument analyzeProject(
            String projectName,
            Path projectRoot,
            String generatedAtIso
    ) throws IOException {
        ExtractionResult extraction = extractor.extractProject(projectRoot);
        return builder.build(projectName, extraction.types(), extraction.parseErrors(), generatedAtIso);
    }

    public String toJson(ArchitectureDocument document) {
        return objectMapper.writer()
                .with(SerializationFeature.INDENT_OUTPUT)
                .writeValueAsString(document);
    }
}
