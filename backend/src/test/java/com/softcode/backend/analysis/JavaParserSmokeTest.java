package com.softcode.backend.analysis;

import com.github.javaparser.StaticJavaParser;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JavaParserSmokeTest {

    @Test
    void parsesSingleJavaSnippetWithoutErrors() {
        String sampleSource = """
                package com.example;

                public class Sample {
                    private String name;

                    public void display() {
                        System.out.println(name);
                    }
                }
                """;

        CompilationUnit cu = StaticJavaParser.parse(sampleSource);

        assertEquals("com.example", cu.getPackageDeclaration().orElseThrow().getNameAsString());
        List<ClassOrInterfaceDeclaration> classes = cu.findAll(ClassOrInterfaceDeclaration.class);
        assertEquals(1, classes.size());
        assertEquals("Sample", classes.getFirst().getNameAsString());
    }

    @Test
    void parsesTaskFlowSampleFilesWithoutErrors() throws IOException {
        Path taskFlowRoot = Path.of("..", "samples", "taskflow", "src", "main", "java");
        assertTrue(Files.isDirectory(taskFlowRoot), "TaskFlow sample directory should exist");

        List<Path> javaFiles;
        try (var stream = Files.walk(taskFlowRoot)) {
            javaFiles = stream.filter(p -> p.toString().endsWith(".java")).toList();
        }

        assertEquals(5, javaFiles.size(), "Expected 5 TaskFlow Java files");

        for (Path javaFile : javaFiles) {
            CompilationUnit cu = StaticJavaParser.parse(javaFile);
            assertTrue(cu.findFirst(ClassOrInterfaceDeclaration.class).isPresent(),
                    "Expected a class or interface declaration in " + javaFile.getFileName());
        }
    }
}
