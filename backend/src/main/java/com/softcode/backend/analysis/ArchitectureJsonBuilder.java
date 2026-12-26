package com.softcode.backend.analysis;

import com.softcode.backend.analysis.ArchitectureDocument.Component;
import com.softcode.backend.analysis.ArchitectureDocument.ComponentType;
import com.softcode.backend.analysis.ArchitectureDocument.Evidence;
import com.softcode.backend.analysis.ArchitectureDocument.Field;
import com.softcode.backend.analysis.ArchitectureDocument.Metadata;
import com.softcode.backend.analysis.ArchitectureDocument.ParseError;
import com.softcode.backend.analysis.ArchitectureDocument.Project;
import com.softcode.backend.analysis.ArchitectureDocument.Relationship;
import com.softcode.backend.analysis.ArchitectureDocument.RelationshipType;
import com.softcode.backend.analysis.ExtractedType.ExtractedField;
import com.softcode.backend.analysis.ExtractedType.TypeRef;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Converts extracted AST facts into a deterministic, schema-compliant
 * {@link ArchitectureDocument} with stable component IDs and file/line evidence.
 */
public class ArchitectureJsonBuilder {

    public static final String ANALYZER_NAME = "SoftCode JavaParser Analyzer 0.1";

    private static final Set<String> CONTROLLER_ANNOTATIONS = Set.of("@RestController", "@Controller");
    private static final Set<String> SERVICE_ANNOTATIONS = Set.of("@Service");
    private static final Set<String> REPOSITORY_ANNOTATIONS = Set.of("@Repository");
    private static final Set<String> ENTITY_ANNOTATIONS = Set.of("@Entity", "@Document", "@Table");
    private static final Set<String> CONFIGURATION_ANNOTATIONS = Set.of("@Configuration", "@SpringBootApplication");
    private static final Set<String> REPOSITORY_BASE_TYPES = Set.of(
            "JpaRepository",
            "CrudRepository",
            "PagingAndSortingRepository",
            "ListCrudRepository",
            "ListPagingAndSortingRepository",
            "ReactiveCrudRepository",
            "Repository"
    );

    public ArchitectureDocument build(
            String projectName,
            List<ExtractedType> extractedTypes,
            List<ParseError> parseErrors
    ) {
        return build(projectName, extractedTypes, parseErrors, Instant.now().toString());
    }

    public ArchitectureDocument build(
            String projectName,
            List<ExtractedType> extractedTypes,
            List<ParseError> parseErrors,
            String generatedAtIso
    ) {
        List<ExtractedType> sortedTypes = extractedTypes.stream()
                .sorted(Comparator.comparing(ExtractedType::file).thenComparing(ExtractedType::name))
                .toList();

        List<Component> components = new ArrayList<>(sortedTypes.size());
        Map<String, String> idByQualifiedName = new HashMap<>();
        Map<String, List<String>> idsBySimpleName = new HashMap<>();

        for (int i = 0; i < sortedTypes.size(); i++) {
            ExtractedType extracted = sortedTypes.get(i);
            String id = "C" + (i + 1);

            List<Field> fields = extracted.fields().stream()
                    .map(f -> new Field(f.name(), f.type(), f.startLine()))
                    .toList();

            Component component = new Component(
                    id,
                    extracted.name(),
                    classifyComponent(extracted),
                    extracted.packageName(),
                    extracted.file(),
                    extracted.line(),
                    extracted.annotations(),
                    fields,
                    extracted.methods()
            );
            components.add(component);
            idByQualifiedName.put(extracted.qualifiedName(), id);
            idsBySimpleName.computeIfAbsent(extracted.name(), k -> new ArrayList<>()).add(id);
        }

        Map<RelationshipKey, Relationship> relationships = new LinkedHashMap<>();

        for (int i = 0; i < sortedTypes.size(); i++) {
            ExtractedType source = sortedTypes.get(i);
            String fromId = components.get(i).id();

            // 1. Field dependencies (highest priority evidence for DEPENDS_ON)
            for (ExtractedField field : source.fields()) {
                for (String referencedType : field.referencedTypes()) {
                    String toId = resolveTargetId(referencedType, idByQualifiedName, idsBySimpleName);
                    if (toId != null && !toId.equals(fromId)) {
                        addRelationship(
                                relationships,
                                fromId,
                                toId,
                                RelationshipType.DEPENDS_ON,
                                new Evidence(
                                        source.file(),
                                        field.startLine(),
                                        field.endLine(),
                                        "Field of type " + referencedType
                                )
                        );
                    }
                }
            }

            // 2. Constructor injection dependencies (added only if not already captured by field)
            for (TypeRef paramRef : source.constructorParams()) {
                String toId = resolveTargetId(paramRef.typeName(), idByQualifiedName, idsBySimpleName);
                if (toId != null && !toId.equals(fromId)) {
                    addRelationship(
                            relationships,
                            fromId,
                            toId,
                            RelationshipType.DEPENDS_ON,
                            new Evidence(
                                    source.file(),
                                    paramRef.startLine(),
                                    paramRef.endLine(),
                                    paramRef.detail()
                            )
                    );
                }
            }

            // 3. Inheritance / interface relationships
            for (TypeRef extRef : source.extendedTypes()) {
                String toId = resolveTargetId(extRef.typeName(), idByQualifiedName, idsBySimpleName);
                if (toId != null && !toId.equals(fromId)) {
                    addRelationship(
                            relationships,
                            fromId,
                            toId,
                            RelationshipType.EXTENDS,
                            new Evidence(source.file(), extRef.startLine(), extRef.endLine(), extRef.detail())
                    );
                }
            }

            for (TypeRef implRef : source.implementedTypes()) {
                String toId = resolveTargetId(implRef.typeName(), idByQualifiedName, idsBySimpleName);
                if (toId != null && !toId.equals(fromId)) {
                    addRelationship(
                            relationships,
                            fromId,
                            toId,
                            RelationshipType.IMPLEMENTS,
                            new Evidence(source.file(), implRef.startLine(), implRef.endLine(), implRef.detail())
                    );
                }
            }

            // 4. Repository -> Entity access relationships
            for (TypeRef accessRef : source.accessedTypes()) {
                String toId = resolveTargetId(accessRef.typeName(), idByQualifiedName, idsBySimpleName);
                if (toId != null && !toId.equals(fromId)) {
                    addRelationship(
                            relationships,
                            fromId,
                            toId,
                            RelationshipType.ACCESSES,
                            new Evidence(source.file(), accessRef.startLine(), accessRef.endLine(), accessRef.detail())
                    );
                }
            }
        }

        Metadata metadata = new Metadata(
                ANALYZER_NAME,
                generatedAtIso,
                parseErrors == null ? List.of() : List.copyOf(parseErrors)
        );

        return new ArchitectureDocument(
                ArchitectureDocument.SCHEMA_VERSION,
                metadata,
                new Project(projectName, ArchitectureDocument.LANGUAGE_JAVA),
                List.copyOf(components),
                List.copyOf(relationships.values())
        );
    }

    private ComponentType classifyComponent(ExtractedType type) {
        if (hasAny(type.annotations(), CONTROLLER_ANNOTATIONS)) {
            return ComponentType.CONTROLLER;
        }
        if (hasAny(type.annotations(), SERVICE_ANNOTATIONS)) {
            return ComponentType.SERVICE;
        }
        if (hasAny(type.annotations(), REPOSITORY_ANNOTATIONS) || extendsRepositoryBase(type)) {
            return ComponentType.REPOSITORY;
        }
        if (hasAny(type.annotations(), ENTITY_ANNOTATIONS)) {
            return ComponentType.ENTITY;
        }
        if (hasAny(type.annotations(), CONFIGURATION_ANNOTATIONS)) {
            return ComponentType.CONFIGURATION;
        }
        String pkg = type.packageName() == null ? "" : type.packageName().toLowerCase();
        String name = type.name();
        if (pkg.endsWith(".dto") || pkg.contains(".dto.") || name.endsWith("Dto") || name.endsWith("DTO")) {
            return ComponentType.DTO;
        }
        return ComponentType.OTHER;
    }

    private boolean extendsRepositoryBase(ExtractedType type) {
        return type.extendedTypes().stream()
                .anyMatch(ref -> REPOSITORY_BASE_TYPES.contains(ref.typeName()));
    }

    private boolean hasAny(List<String> annotations, Set<String> targets) {
        for (String annotation : annotations) {
            if (targets.contains(annotation)) {
                return true;
            }
        }
        return false;
    }

    private String resolveTargetId(
            String typeName,
            Map<String, String> idByQualifiedName,
            Map<String, List<String>> idsBySimpleName
    ) {
        String exact = idByQualifiedName.get(typeName);
        if (exact != null) {
            return exact;
        }
        List<String> candidates = idsBySimpleName.get(typeName);
        if (candidates != null && candidates.size() == 1) {
            return candidates.getFirst();
        }
        return null;
    }

    private void addRelationship(
            Map<RelationshipKey, Relationship> relationships,
            String from,
            String to,
            RelationshipType type,
            Evidence evidence
    ) {
        RelationshipKey key = new RelationshipKey(from, to, type);
        relationships.putIfAbsent(key, new Relationship(from, to, type, evidence));
    }

    private record RelationshipKey(String from, String to, RelationshipType type) {
    }
}
