package com.softcode.backend.analysis;

import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Path;

/**
 * Spring service exposing SoftCode's JavaParser-based static architecture analysis
 * for backend orchestration and integration endpoints.
 */
@Service
public class StaticAnalysisService {

    private final StaticCodeAnalyzer analyzer;

    public StaticAnalysisService() {
        this(new StaticCodeAnalyzer());
    }

    public StaticAnalysisService(StaticCodeAnalyzer analyzer) {
        this.analyzer = analyzer;
    }

    public ArchitectureDocument analyzeProject(String projectName, Path projectRoot) throws IOException {
        return analyzer.analyzeProject(projectName, projectRoot);
    }

    public ArchitectureDocument analyzeProject(
            String projectName,
            Path projectRoot,
            String generatedAtIso
    ) throws IOException {
        return analyzer.analyzeProject(projectName, projectRoot, generatedAtIso);
    }

    public String analyzeProjectToJson(String projectName, Path projectRoot) throws IOException {
        return analyzer.toJson(analyzer.analyzeProject(projectName, projectRoot));
    }

    public String analyzeProjectToJson(
            String projectName,
            Path projectRoot,
            String generatedAtIso
    ) throws IOException {
        return analyzer.toJson(analyzer.analyzeProject(projectName, projectRoot, generatedAtIso));
    }

    public String toJson(ArchitectureDocument document) {
        return analyzer.toJson(document);
    }
}
