package com.softcode.backend.analysis;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

/**
 * Schema-compliant Java representation of {@code schemas/architecture-v0.schema.json} (version {@code 0.1}).
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ArchitectureDocument(
        String schemaVersion,
        Metadata metadata,
        Project project,
        List<Component> components,
        List<Relationship> relationships
) {
    public static final String SCHEMA_VERSION = "0.1";
    public static final String LANGUAGE_JAVA = "Java";

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Metadata(
            String analyzer,
            String generatedAt,
            List<ParseError> parseErrors
    ) {
    }

    public record ParseError(
            String file,
            String message
    ) {
    }

    public record Project(
            String name,
            String language
    ) {
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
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

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Field(
            String name,
            String type,
            Integer line
    ) {
    }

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

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Evidence(
            String file,
            Integer startLine,
            Integer endLine,
            String detail
    ) {
    }
}
