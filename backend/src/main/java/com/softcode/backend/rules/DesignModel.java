package com.softcode.backend.rules;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

/**
 * Java representation of {@code schemas/design.schema.json}.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record DesignModel(
        List<Node> nodes,
        List<Edge> edges
) {
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Node(String id, NodeType type) {
    }

    public enum NodeType {
        LOAD_BALANCER,
        APP_INSTANCE,
        DATABASE,
        CACHE
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Edge(String source, String target) {
    }
}
