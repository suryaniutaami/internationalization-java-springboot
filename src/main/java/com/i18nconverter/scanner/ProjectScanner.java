package com.i18nconverter.scanner;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Memindai seluruh berkas .java pada project_path secara rekursif.
 */
public class ProjectScanner {

    private static final List<String> EXCLUDED_DIR_NAMES = List.of(
            "target", "build", ".git", ".idea", ".mvn", "node_modules", "out", "bin", ".settings"
    );

    public List<SourceFile> scanJavaFiles(String projectPath) throws IOException {
        return scanByExtension(projectPath, ".java");
    }

    public List<SourceFile> scanByExtension(String projectPath, String extension) throws IOException {
        Path root = Paths.get(projectPath);
        if (!Files.exists(root)) {
            throw new IOException("Project path tidak ditemukan: " + projectPath);
        }
        if (!Files.isDirectory(root)) {
            throw new IOException("Project path bukan direktori: " + projectPath);
        }

        List<SourceFile> sourceFiles = new ArrayList<>();

        try (Stream<Path> walk = Files.walk(root)) {
            List<Path> matchedPaths = walk
                    .filter(Files::isRegularFile)
                    .filter(p -> p.toString().endsWith(extension))
                    .filter(p -> !isInsideExcludedDir(root, p))
                    .sorted(Comparator.comparing(Path::toString))
                    .collect(Collectors.toList());

            for (Path path : matchedPaths) {
                String content = readFileContent(path);
                String relativePath = root.relativize(path).toString().replace('\\', '/');
                sourceFiles.add(new SourceFile(relativePath, path.toAbsolutePath().toString(), content));
            }
        }

        return sourceFiles;
    }

    private boolean isInsideExcludedDir(Path root, Path filePath) {
        Path relative = root.relativize(filePath);
        for (Path segment : relative) {
            if (EXCLUDED_DIR_NAMES.contains(segment.toString())) {
                return true;
            }
        }
        return false;
    }

    private String readFileContent(Path path) throws IOException {
        byte[] bytes = Files.readAllBytes(path);
        return new String(bytes, StandardCharsets.UTF_8);
    }
}
