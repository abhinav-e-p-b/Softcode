package com.softcode.backend.submission;

import java.util.List;

import com.softcode.backend.rules.DesignModel.NodeType;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record DesignRequest(
        @NotNull(message = "nodes is required")
        @Size(min = 1, max = 50, message = "nodes must contain between 1 and 50 items")
        List<@Valid NodeRequest> nodes,

        @NotNull(message = "edges is required")
        @Size(max = 200, message = "edges must contain at most 200 items")
        List<@Valid EdgeRequest> edges) {

    public record NodeRequest(
            @NotBlank(message = "node id is required")
            String id,
            @NotNull(message = "node type is required")
            NodeType type) {
    }

    public record EdgeRequest(
            @NotBlank(message = "edge source is required")
            String source,
            @NotBlank(message = "edge target is required")
            String target) {
    }
}
