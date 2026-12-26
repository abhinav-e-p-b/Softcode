package com.softcode.backend.analysis;

import java.util.List;

/**
 * Intermediate AST-derived representation of a single Java type before cross-file
 * component ID assignment and relationship resolution.
 */
public record ExtractedType(
        String name,
        String packageName,
        String file,
        Integer line,
        boolean isInterface,
        List<String> annotations,
        List<ExtractedField> fields,
        List<String> methods,
        List<TypeRef> constructorParams,
        List<TypeRef> extendedTypes,
        List<TypeRef> implementedTypes,
        List<TypeRef> accessedTypes
) {
    public String qualifiedName() {
        return packageName == null || packageName.isBlank()
                ? name
                : packageName + "." + name;
    }

    public record ExtractedField(
            String name,
            String type,
            List<String> referencedTypes,
            Integer startLine,
            Integer endLine
    ) {
    }

    public record TypeRef(
            String typeName,
            Integer startLine,
            Integer endLine,
            String detail
    ) {
    }
}
