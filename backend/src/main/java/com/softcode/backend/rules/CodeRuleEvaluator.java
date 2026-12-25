package com.softcode.backend.rules;

import com.softcode.backend.rules.ArchitectureModel.Component;
import com.softcode.backend.rules.ArchitectureModel.ComponentType;
import com.softcode.backend.rules.ArchitectureModel.Evidence;
import com.softcode.backend.rules.ArchitectureModel.Relationship;
import com.softcode.backend.rules.Finding.Certainty;
import com.softcode.backend.rules.Finding.FindingEvidence;
import com.softcode.backend.rules.Finding.FindingStatus;
import com.softcode.backend.rules.Finding.Severity;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Deterministic evaluator for Phase 1 code rules ({@code ARCH-01} and {@code ARCH-02}).
 */
public class CodeRuleEvaluator {

    public static final String ARCH_01_ID = "ARCH-01";
    public static final String ARCH_01_TITLE = "No upward dependency on controllers";
    public static final String ARCH_02_ID = "ARCH-02";
    public static final String ARCH_02_TITLE = "No direct controller-to-repository dependency";

    public EvaluationResult evaluateAll(ArchitectureModel model) {
        List<Finding> findings = List.of(
                evaluateArch01(model),
                evaluateArch02(model)
        );
        return new EvaluationResult(
                ScoreCalculator.computeScore(findings),
                ScoreCalculator.summarize(findings),
                findings
        );
    }

    /**
     * ARCH-01: Services and repositories must not depend on controllers.
     */
    public Finding evaluateArch01(ArchitectureModel model) {
        List<Component> components = safeList(model.components());
        List<Relationship> relationships = safeList(model.relationships());
        Map<String, Component> byId = indexById(components);

        boolean hasLowerLayer = components.stream()
                .anyMatch(c -> c.type() == ComponentType.SERVICE || c.type() == ComponentType.REPOSITORY);

        if (!hasLowerLayer) {
            return new Finding(
                    UUID.randomUUID(),
                    ARCH_01_ID,
                    ARCH_01_TITLE,
                    FindingStatus.UNKNOWN,
                    Severity.HIGH,
                    Certainty.OBSERVED,
                    "No services or repositories were found to check.",
                    List.of()
            );
        }

        List<FindingEvidence> violations = new ArrayList<>();
        String firstFrom = null;
        String firstTo = null;

        for (Relationship rel : relationships) {
            Component src = byId.get(rel.from());
            Component dst = byId.get(rel.to());
            if (src != null && dst != null
                    && (src.type() == ComponentType.SERVICE || src.type() == ComponentType.REPOSITORY)
                    && dst.type() == ComponentType.CONTROLLER) {
                if (firstFrom == null) {
                    firstFrom = src.name();
                    firstTo = dst.name();
                }
                violations.add(toFindingEvidence(rel.evidence()));
            }
        }

        if (violations.isEmpty()) {
            return new Finding(
                    UUID.randomUUID(),
                    ARCH_01_ID,
                    ARCH_01_TITLE,
                    FindingStatus.PASS,
                    Severity.HIGH,
                    Certainty.OBSERVED,
                    "No service or repository depends on a controller.",
                    List.of()
            );
        }

        String message = violations.size() == 1
                ? firstFrom + " depends on controller " + firstTo + ", violating layered architecture."
                : firstFrom + " depends on controller " + firstTo + " (and " + (violations.size() - 1) + " more violation(s)), violating layered architecture.";

        return new Finding(
                UUID.randomUUID(),
                ARCH_01_ID,
                ARCH_01_TITLE,
                FindingStatus.CONCERN,
                Severity.HIGH,
                Certainty.OBSERVED,
                message,
                violations
        );
    }

    /**
     * ARCH-02: A controller must reach data through a service, not directly via a repository.
     */
    public Finding evaluateArch02(ArchitectureModel model) {
        List<Component> components = safeList(model.components());
        List<Relationship> relationships = safeList(model.relationships());
        Map<String, Component> byId = indexById(components);

        boolean hasController = components.stream()
                .anyMatch(c -> c.type() == ComponentType.CONTROLLER);

        if (!hasController) {
            return new Finding(
                    UUID.randomUUID(),
                    ARCH_02_ID,
                    ARCH_02_TITLE,
                    FindingStatus.UNKNOWN,
                    Severity.HIGH,
                    Certainty.OBSERVED,
                    "No controllers were found to check.",
                    List.of()
            );
        }

        List<FindingEvidence> violations = new ArrayList<>();
        String firstFrom = null;
        String firstTo = null;

        for (Relationship rel : relationships) {
            Component src = byId.get(rel.from());
            Component dst = byId.get(rel.to());
            if (src != null && dst != null
                    && src.type() == ComponentType.CONTROLLER
                    && dst.type() == ComponentType.REPOSITORY) {
                if (firstFrom == null) {
                    firstFrom = src.name();
                    firstTo = dst.name();
                }
                violations.add(toFindingEvidence(rel.evidence()));
            }
        }

        if (violations.isEmpty()) {
            return new Finding(
                    UUID.randomUUID(),
                    ARCH_02_ID,
                    ARCH_02_TITLE,
                    FindingStatus.PASS,
                    Severity.HIGH,
                    Certainty.OBSERVED,
                    "Controllers only depend on services.",
                    List.of()
            );
        }

        String message = violations.size() == 1
                ? firstFrom + " uses " + firstTo + " without going through a service."
                : firstFrom + " uses " + firstTo + " without going through a service (and " + (violations.size() - 1) + " more violation(s)).";

        return new Finding(
                UUID.randomUUID(),
                ARCH_02_ID,
                ARCH_02_TITLE,
                FindingStatus.CONCERN,
                Severity.HIGH,
                Certainty.OBSERVED,
                message,
                violations
        );
    }

    private static FindingEvidence toFindingEvidence(Evidence evidence) {
        if (evidence == null) {
            return FindingEvidence.code(null, null, null, null);
        }
        return FindingEvidence.code(
                evidence.file(),
                evidence.startLine(),
                evidence.endLine(),
                evidence.detail()
        );
    }

    private static Map<String, Component> indexById(List<Component> components) {
        Map<String, Component> map = new HashMap<>();
        for (Component component : components) {
            map.put(component.id(), component);
        }
        return map;
    }

    private static <T> List<T> safeList(List<T> list) {
        return list == null ? List.of() : list;
    }
}
