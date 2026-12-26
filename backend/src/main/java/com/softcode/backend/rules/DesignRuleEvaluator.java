package com.softcode.backend.rules;

import com.softcode.backend.rules.DesignModel.Edge;
import com.softcode.backend.rules.DesignModel.Node;
import com.softcode.backend.rules.DesignModel.NodeType;
import com.softcode.backend.rules.Finding.Certainty;
import com.softcode.backend.rules.Finding.FindingEvidence;
import com.softcode.backend.rules.Finding.FindingStatus;
import com.softcode.backend.rules.Finding.Severity;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;

/**
 * Deterministic evaluator for Phase 1 design rules ({@code SCALE-01} and {@code SCALE-02}).
 */
public class DesignRuleEvaluator {

    public static final String SCALE_01_ID = "SCALE-01";
    public static final String SCALE_01_TITLE = "Load balancer routes to multiple app instances";
    public static final String SCALE_02_ID = "SCALE-02";
    public static final String SCALE_02_TITLE = "Shared database across multiple instances uses a cache";

    public EvaluationResult evaluateAll(DesignModel model) {
        List<Finding> findings = List.of(
                evaluateScale01(model),
                evaluateScale02(model)
        );
        return new EvaluationResult(
                ScoreCalculator.computeScore(findings),
                ScoreCalculator.summarize(findings),
                findings
        );
    }

    /**
     * SCALE-01: Each load balancer must route traffic to at least two distinct app instances.
     */
    public Finding evaluateScale01(DesignModel model) {
        List<Node> nodes = safeList(model.nodes());
        List<Edge> edges = safeList(model.edges());
        Map<String, Node> byId = indexById(nodes);

        List<Node> loadBalancers = nodes.stream()
                .filter(n -> n.type() == NodeType.LOAD_BALANCER)
                .toList();

        if (loadBalancers.isEmpty()) {
            return new Finding(
                    UUID.randomUUID(),
                    SCALE_01_ID,
                    SCALE_01_TITLE,
                    FindingStatus.UNKNOWN,
                    Severity.HIGH,
                    Certainty.OBSERVED,
                    "No load balancer was found in the design to check.",
                    List.of()
            );
        }

        List<FindingEvidence> concerns = new ArrayList<>();
        List<FindingEvidence> passes = new ArrayList<>();
        String firstLbId = null;
        int firstAppCount = 0;

        for (Node lb : loadBalancers) {
            Set<String> appIds = new TreeSet<>();
            for (Edge edge : edges) {
                if (lb.id().equals(edge.source())) {
                    Node target = byId.get(edge.target());
                    if (target != null && target.type() == NodeType.APP_INSTANCE) {
                        appIds.add(target.id());
                    }
                }
            }

            List<String> evidenceIds = new ArrayList<>();
            evidenceIds.add(lb.id());
            evidenceIds.addAll(appIds);

            if (appIds.size() < 2) {
                if (firstLbId == null) {
                    firstLbId = lb.id();
                    firstAppCount = appIds.size();
                }
                concerns.add(FindingEvidence.design(
                        evidenceIds,
                        lb.id() + " connects to " + appIds.size() + " app instance(s)"
                ));
            } else {
                passes.add(FindingEvidence.design(
                        evidenceIds,
                        lb.id() + " connects to " + appIds.size() + " app instances"
                ));
            }
        }

        if (concerns.isEmpty()) {
            return new Finding(
                    UUID.randomUUID(),
                    SCALE_01_ID,
                    SCALE_01_TITLE,
                    FindingStatus.PASS,
                    Severity.HIGH,
                    Certainty.OBSERVED,
                    "The load balancer routes traffic to at least two app instances.",
                    passes
            );
        }

        return new Finding(
                UUID.randomUUID(),
                SCALE_01_ID,
                SCALE_01_TITLE,
                FindingStatus.CONCERN,
                Severity.HIGH,
                Certainty.OBSERVED,
                firstLbId + " routes to only " + firstAppCount + " app instance(s), leaving a single point of failure.",
                concerns
        );
    }

    /**
     * SCALE-02: When two or more app instances share a database, include a cache layer.
     */
    public Finding evaluateScale02(DesignModel model) {
        List<Node> nodes = safeList(model.nodes());
        List<Edge> edges = safeList(model.edges());
        Map<String, Node> byId = indexById(nodes);

        List<Node> databases = nodes.stream()
                .filter(n -> n.type() == NodeType.DATABASE)
                .toList();

        List<FindingEvidence> concerns = new ArrayList<>();
        List<FindingEvidence> passes = new ArrayList<>();
        boolean anySharedDatabase = false;
        String firstDbId = null;
        int firstInstanceCount = 0;

        for (Node db : databases) {
            Set<String> appIds = new TreeSet<>();
            for (Edge edge : edges) {
                if (db.id().equals(edge.target())) {
                    Node source = byId.get(edge.source());
                    if (source != null && source.type() == NodeType.APP_INSTANCE) {
                        appIds.add(source.id());
                    }
                }
            }

            if (appIds.size() < 2) {
                continue;
            }
            anySharedDatabase = true;

            Set<String> cacheIds = new TreeSet<>();
            for (Edge edge : edges) {
                if (appIds.contains(edge.source())) {
                    Node target = byId.get(edge.target());
                    if (target != null && target.type() == NodeType.CACHE) {
                        cacheIds.add(target.id());
                    }
                }
            }

            List<String> evidenceIds = new ArrayList<>(appIds);
            evidenceIds.add(db.id());

            if (cacheIds.isEmpty()) {
                if (firstDbId == null) {
                    firstDbId = db.id();
                    firstInstanceCount = appIds.size();
                }
                concerns.add(FindingEvidence.design(
                        evidenceIds,
                        "Shared database without a CACHE node connected to the app instances"
                ));
            } else {
                evidenceIds.addAll(cacheIds);
                passes.add(FindingEvidence.design(
                        evidenceIds,
                        appIds.size() + " app instances share " + db.id() + " with " + String.join(", ", cacheIds)
                ));
            }
        }

        if (!anySharedDatabase) {
            return new Finding(
                    UUID.randomUUID(),
                    SCALE_02_ID,
                    SCALE_02_TITLE,
                    FindingStatus.UNKNOWN,
                    Severity.MEDIUM,
                    Certainty.OBSERVED,
                    "Fewer than two app instances share a database, so this rule was not evaluated.",
                    List.of()
            );
        }

        if (concerns.isEmpty()) {
            return new Finding(
                    UUID.randomUUID(),
                    SCALE_02_ID,
                    SCALE_02_TITLE,
                    FindingStatus.PASS,
                    Severity.MEDIUM,
                    Certainty.OBSERVED,
                    "Multiple app instances share a database and use a cache.",
                    passes
            );
        }

        return new Finding(
                UUID.randomUUID(),
                SCALE_02_ID,
                SCALE_02_TITLE,
                FindingStatus.CONCERN,
                Severity.MEDIUM,
                Certainty.OBSERVED,
                firstInstanceCount + " app instances share " + firstDbId + " without a cache layer.",
                concerns
        );
    }

    private static Map<String, Node> indexById(List<Node> nodes) {
        Map<String, Node> map = new HashMap<>();
        for (Node node : nodes) {
            map.put(node.id(), node);
        }
        return map;
    }

    private static <T> List<T> safeList(List<T> list) {
        return list == null ? List.of() : list;
    }
}
