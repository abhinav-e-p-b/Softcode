package com.softcode.backend.analysis;

import com.github.javaparser.JavaParser;
import com.github.javaparser.ParseResult;
import com.github.javaparser.ParserConfiguration;
import com.github.javaparser.Problem;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.Node;
import com.github.javaparser.ast.NodeList;
import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration;
import com.github.javaparser.ast.body.ConstructorDeclaration;
import com.github.javaparser.ast.body.EnumDeclaration;
import com.github.javaparser.ast.body.FieldDeclaration;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.body.Parameter;
import com.github.javaparser.ast.body.RecordDeclaration;
import com.github.javaparser.ast.body.TypeDeclaration;
import com.github.javaparser.ast.body.VariableDeclarator;
import com.github.javaparser.ast.expr.AnnotationExpr;
import com.github.javaparser.ast.type.ClassOrInterfaceType;
import com.github.javaparser.ast.type.Type;
import com.softcode.backend.analysis.ArchitectureDocument.ParseError;
import com.softcode.backend.analysis.ExtractedType.ExtractedField;
import com.softcode.backend.analysis.ExtractedType.TypeRef;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Parses Java source files using JavaParser and extracts classes, annotations,
 * fields, methods, and raw type-level dependency references with file/line evidence.
 */
public class JavaSourceExtractor {

    private static final Set<String> REPOSITORY_BASE_TYPES = Set.of(
            "JpaRepository",
            "CrudRepository",
            "PagingAndSortingRepository",
            "ListCrudRepository",
            "ListPagingAndSortingRepository",
            "ReactiveCrudRepository",
            "Repository"
    );

    private final JavaParser javaParser;

    public JavaSourceExtractor() {
        ParserConfiguration config = new ParserConfiguration()
                .setLanguageLevel(ParserConfiguration.LanguageLevel.JAVA_21);
        this.javaParser = new JavaParser(config);
    }

    public ExtractionResult extractProject(Path projectRoot) throws IOException {
        if (projectRoot == null || !Files.isDirectory(projectRoot)) {
            throw new IllegalArgumentException("Project root directory does not exist: " + projectRoot);
        }

        List<Path> javaFiles;
        try (Stream<Path> stream = Files.walk(projectRoot)) {
            javaFiles = stream
                    .filter(Files::isRegularFile)
                    .filter(p -> p.toString().endsWith(".java"))
                    .sorted(Comparator.comparing(p -> normalizeRelativePath(projectRoot, p)))
                    .toList();
        }

        List<ExtractedType> extractedTypes = new ArrayList<>();
        List<ParseError> parseErrors = new ArrayList<>();

        for (Path javaFile : javaFiles) {
            String relativePath = normalizeRelativePath(projectRoot, javaFile);
            FileExtractionResult fileResult = extractFile(javaFile, relativePath);
            extractedTypes.addAll(fileResult.types());
            parseErrors.addAll(fileResult.parseErrors());
        }

        return new ExtractionResult(List.copyOf(extractedTypes), List.copyOf(parseErrors));
    }

    public FileExtractionResult extractFile(Path javaFile, String relativePath) {
        try {
            ParseResult<CompilationUnit> result = javaParser.parse(javaFile);
            List<ParseError> errors = collectProblems(relativePath, result.getProblems());

            Optional<CompilationUnit> cuOpt = result.getResult();
            if (cuOpt.isEmpty()) {
                if (errors.isEmpty()) {
                    errors.add(new ParseError(relativePath, "Unable to parse Java file."));
                }
                return new FileExtractionResult(List.of(), List.copyOf(errors));
            }

            List<ExtractedType> types = extractCompilationUnit(cuOpt.get(), relativePath);
            return new FileExtractionResult(types, List.copyOf(errors));
        } catch (IOException ex) {
            return new FileExtractionResult(
                    List.of(),
                    List.of(new ParseError(relativePath, "Failed to read file: " + ex.getMessage()))
            );
        }
    }

    public FileExtractionResult extractSource(String sourceCode, String relativePath) {
        ParseResult<CompilationUnit> result = javaParser.parse(sourceCode);
        List<ParseError> errors = collectProblems(relativePath, result.getProblems());

        Optional<CompilationUnit> cuOpt = result.getResult();
        if (cuOpt.isEmpty()) {
            if (errors.isEmpty()) {
                errors.add(new ParseError(relativePath, "Unable to parse Java source."));
            }
            return new FileExtractionResult(List.of(), List.copyOf(errors));
        }

        List<ExtractedType> types = extractCompilationUnit(cuOpt.get(), relativePath);
        return new FileExtractionResult(types, List.copyOf(errors));
    }

    private List<ExtractedType> extractCompilationUnit(CompilationUnit cu, String relativePath) {
        String packageName = cu.getPackageDeclaration()
                .map(pd -> pd.getNameAsString())
                .orElse("");

        List<ExtractedType> types = new ArrayList<>();
        for (TypeDeclaration<?> typeDecl : cu.findAll(TypeDeclaration.class)) {
            if (typeDecl instanceof ClassOrInterfaceDeclaration classOrInterface) {
                types.add(extractClassOrInterface(classOrInterface, packageName, relativePath));
            } else if (typeDecl instanceof RecordDeclaration recordDecl) {
                types.add(extractRecord(recordDecl, packageName, relativePath));
            } else if (typeDecl instanceof EnumDeclaration enumDecl) {
                types.add(extractEnum(enumDecl, packageName, relativePath));
            }
        }
        return types;
    }

    private ExtractedType extractClassOrInterface(
            ClassOrInterfaceDeclaration decl,
            String packageName,
            String relativePath
    ) {
        List<String> annotations = extractAnnotations(decl.getAnnotations());
        List<ExtractedField> fields = extractFields(decl.getFields());
        List<String> methods = extractMethodNames(decl.getMethods());
        List<TypeRef> constructorParams = extractConstructorParams(decl.getConstructors());

        List<TypeRef> extendedTypes = new ArrayList<>();
        List<TypeRef> accessedTypes = new ArrayList<>();

        for (ClassOrInterfaceType extended : decl.getExtendedTypes()) {
            String simpleName = extended.getNameAsString();
            Integer startLine = startLineOf(extended);
            Integer endLine = endLineOf(extended);
            extendedTypes.add(new TypeRef(
                    simpleName,
                    startLine,
                    endLine,
                    "Extends " + simpleName
            ));

            if (REPOSITORY_BASE_TYPES.contains(simpleName)) {
                extended.getTypeArguments().ifPresent(args -> {
                    if (!args.isEmpty()) {
                        Type entityArg = args.get(0);
                        String entityName = extractSimpleTypeName(entityArg);
                        if (entityName != null) {
                            accessedTypes.add(new TypeRef(
                                    entityName,
                                    startLineOf(entityArg),
                                    endLineOf(entityArg),
                                    "Repository manages entity " + entityName
                            ));
                        }
                    }
                });
            }
        }

        List<TypeRef> implementedTypes = new ArrayList<>();
        for (ClassOrInterfaceType implemented : decl.getImplementedTypes()) {
            String simpleName = implemented.getNameAsString();
            implementedTypes.add(new TypeRef(
                    simpleName,
                    startLineOf(implemented),
                    endLineOf(implemented),
                    "Implements " + simpleName
            ));
        }

        return new ExtractedType(
                decl.getNameAsString(),
                packageName,
                relativePath,
                startLineOf(decl),
                decl.isInterface(),
                annotations,
                fields,
                methods,
                constructorParams,
                extendedTypes,
                implementedTypes,
                accessedTypes
        );
    }

    private ExtractedType extractRecord(
            RecordDeclaration decl,
            String packageName,
            String relativePath
    ) {
        List<String> annotations = extractAnnotations(decl.getAnnotations());
        List<ExtractedField> fields = new ArrayList<>();
        for (Parameter param : decl.getParameters()) {
            String typeText = param.getType().asString();
            fields.add(new ExtractedField(
                    param.getNameAsString(),
                    typeText,
                    collectReferencedSimpleNames(param.getType()),
                    startLineOf(param),
                    endLineOf(param)
            ));
        }
        fields.addAll(extractFields(decl.getFields()));

        List<String> methods = extractMethodNames(decl.getMethods());
        List<TypeRef> implementedTypes = decl.getImplementedTypes().stream()
                .map(t -> new TypeRef(
                        t.getNameAsString(),
                        startLineOf(t),
                        endLineOf(t),
                        "Implements " + t.getNameAsString()
                ))
                .toList();

        return new ExtractedType(
                decl.getNameAsString(),
                packageName,
                relativePath,
                startLineOf(decl),
                false,
                annotations,
                fields,
                methods,
                List.of(),
                List.of(),
                implementedTypes,
                List.of()
        );
    }

    private ExtractedType extractEnum(
            EnumDeclaration decl,
            String packageName,
            String relativePath
    ) {
        List<String> annotations = extractAnnotations(decl.getAnnotations());
        List<ExtractedField> fields = extractFields(decl.getFields());
        List<String> methods = extractMethodNames(decl.getMethods());
        List<TypeRef> implementedTypes = decl.getImplementedTypes().stream()
                .map(t -> new TypeRef(
                        t.getNameAsString(),
                        startLineOf(t),
                        endLineOf(t),
                        "Implements " + t.getNameAsString()
                ))
                .toList();

        return new ExtractedType(
                decl.getNameAsString(),
                packageName,
                relativePath,
                startLineOf(decl),
                false,
                annotations,
                fields,
                methods,
                List.of(),
                List.of(),
                implementedTypes,
                List.of()
        );
    }

    private List<String> extractAnnotations(NodeList<AnnotationExpr> annotationExprs) {
        Set<String> annotations = new LinkedHashSet<>();
        for (AnnotationExpr expr : annotationExprs) {
            annotations.add("@" + expr.getNameAsString());
        }
        return List.copyOf(annotations);
    }

    private List<ExtractedField> extractFields(List<FieldDeclaration> fieldDeclarations) {
        List<ExtractedField> fields = new ArrayList<>();
        for (FieldDeclaration fieldDecl : fieldDeclarations) {
            Integer startLine = startLineOf(fieldDecl);
            Integer endLine = endLineOf(fieldDecl);
            for (VariableDeclarator variable : fieldDecl.getVariables()) {
                Type fieldType = variable.getType();
                fields.add(new ExtractedField(
                        variable.getNameAsString(),
                        fieldType.asString(),
                        collectReferencedSimpleNames(fieldType),
                        startLine,
                        endLine
                ));
            }
        }
        return fields;
    }

    private List<String> extractMethodNames(List<MethodDeclaration> methodDeclarations) {
        return methodDeclarations.stream()
                .map(MethodDeclaration::getNameAsString)
                .toList();
    }

    private List<TypeRef> extractConstructorParams(List<ConstructorDeclaration> constructors) {
        List<TypeRef> refs = new ArrayList<>();
        for (ConstructorDeclaration ctor : constructors) {
            for (Parameter param : ctor.getParameters()) {
                Integer startLine = startLineOf(param);
                Integer endLine = endLineOf(param);
                for (String typeName : collectReferencedSimpleNames(param.getType())) {
                    refs.add(new TypeRef(
                            typeName,
                            startLine,
                            endLine,
                            "Constructor parameter of type " + typeName
                    ));
                }
            }
        }
        return refs;
    }

    private List<String> collectReferencedSimpleNames(Type type) {
        Set<String> names = new LinkedHashSet<>();
        collectSimpleNamesRecursive(type, names);
        return List.copyOf(names);
    }

    private void collectSimpleNamesRecursive(Type type, Set<String> names) {
        if (type.isClassOrInterfaceType()) {
            ClassOrInterfaceType cit = type.asClassOrInterfaceType();
            names.add(cit.getNameAsString());
            cit.getTypeArguments().ifPresent(args -> {
                for (Type arg : args) {
                    collectSimpleNamesRecursive(arg, names);
                }
            });
        } else if (type.isArrayType()) {
            collectSimpleNamesRecursive(type.asArrayType().getComponentType(), names);
        }
    }

    private String extractSimpleTypeName(Type type) {
        if (type.isClassOrInterfaceType()) {
            return type.asClassOrInterfaceType().getNameAsString();
        }
        return null;
    }

    private List<ParseError> collectProblems(String relativePath, List<Problem> problems) {
        List<ParseError> errors = new ArrayList<>();
        for (Problem problem : problems) {
            String message = problem.getVerboseMessage();
            errors.add(new ParseError(
                    relativePath,
                    message == null || message.isBlank() ? problem.getMessage() : message
            ));
        }
        return errors;
    }

    private static String normalizeRelativePath(Path root, Path file) {
        return root.toAbsolutePath().normalize()
                .relativize(file.toAbsolutePath().normalize())
                .toString()
                .replace('\\', '/');
    }

    private static Integer startLineOf(Node node) {
        return node.getBegin().map(pos -> pos.line).orElse(null);
    }

    private static Integer endLineOf(Node node) {
        return node.getEnd().map(pos -> pos.line).orElse(null);
    }

    public record ExtractionResult(List<ExtractedType> types, List<ParseError> parseErrors) {
    }

    public record FileExtractionResult(List<ExtractedType> types, List<ParseError> parseErrors) {
    }
}
