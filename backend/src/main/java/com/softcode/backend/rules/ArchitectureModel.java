package com.softcode.backend.rules;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

/**
 * Java representation of {@code schemas/architecture-v0.schema.json}.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ArchitectureModel(
        String schemaVersion,
        Project project,
        List<Component> components,
        List<Relationship> relationships
) {
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Project(String name, String language) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Component(
            String id,
            String name,
            ComponentType type,
            @JsonProperty("package") String packageName,
            String file,
            Integer line,
            List<String> annotations,
            List<Field> fields,
            List<String> methods
    ) {
    }

    public enum ComponentType {
        CONTROLLER,
        SERVICE,
        REPOSITORY,
        ENTITY,
        DTO,
        CONFIGURATION,
        OTHER
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Field(String name, String type, Integer line) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Relationship(
            String from,
            String to,
            RelationshipType type,
            Evidence evidence
    ) {
    }

    public enum RelationshipType {
        DEPENDS_ON,
        EXTENDS,
        IMPLEMENTS,
        ACCESSES
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Evidence(
            String file,
            Integer startLine,
            Integer endLine,
            String detail
    ) {
    }
}
