package com.i18nconverter;

import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import com.i18nconverter.detector.MessageCandidate;
import com.i18nconverter.engine.DetectorEngine;
import com.i18nconverter.filter.CandidateFilter;
import com.i18nconverter.generator.DuplicateMessageRegistry;
import com.i18nconverter.generator.KeyGenerator;
import com.i18nconverter.generator.PropertiesGenerator;
import com.i18nconverter.report.ReportGenerator;
import com.i18nconverter.scanner.ProjectScanner;
import com.i18nconverter.scanner.SourceFile;

/**
 * Entry point CLI untuk menjalankan pipeline:
 * ProjectScanner -> DetectorEngine -> CandidateFilter -> KeyGenerator -> PropertiesGenerator.
 */
public class Main {

    public static void main(String[] args) {
        try {
            CliConfig config = parseArgs(args);
            run(config);
        } catch (Exception e) {
            System.err.println("[ERROR] " + e.getMessage());
            printUsage();
            System.exit(1);
        }
    }

    private static void run(CliConfig config) throws IOException {
        ProjectScanner scanner = new ProjectScanner();
        DetectorEngine detectorEngine = new DetectorEngine();
        CandidateFilter candidateFilter = new CandidateFilter();
        KeyGenerator keyGenerator = new KeyGenerator();
        DuplicateMessageRegistry registry = new DuplicateMessageRegistry();
        PropertiesGenerator propertiesGenerator = new PropertiesGenerator(config.sourceLocale);
        ReportGenerator reportGenerator = new ReportGenerator();

        System.out.println("[INFO] Project path  : " + config.projectPath);
        System.out.println("[INFO] Output dir    : " + config.outputDir);
        System.out.println("[INFO] Locales       : " + config.targetLocales);
        System.out.println("[INFO] Source locale : " + config.sourceLocale);

        List<SourceFile> sourceFiles = scanner.scanJavaFiles(config.projectPath);
        System.out.println("[INFO] Java files found     : " + sourceFiles.size());

        List<MessageCandidate> candidates = detectorEngine.detectAll(sourceFiles);
        System.out.println("[INFO] Raw candidates found : " + candidates.size());

        candidateFilter.filterAll(candidates);

        int eligibleCount = 0;
        int ignoredCount = 0;
        List<MessageCandidate> eligibleCandidates = new ArrayList<>();

        for (MessageCandidate candidate : candidates) {
            if (candidate.getStatus() == MessageCandidate.Status.ELIGIBLE) {
                String proposedKey = keyGenerator.generateKey(candidate);
                String finalKey = registry.register(proposedKey, candidate);
                candidate.setI18nKey(finalKey);
                eligibleCandidates.add(candidate);
                eligibleCount++;
            } else if (candidate.getStatus() == MessageCandidate.Status.IGNORED) {
                ignoredCount++;
            }
        }

        propertiesGenerator.generateAll(
                registry.getAllEntries(),
                config.targetLocales,
                config.outputDir
        );
        reportGenerator.generate(candidates, config.outputDir);

        System.out.println("[INFO] Eligible candidates  : " + eligibleCount);
        System.out.println("[INFO] Ignored candidates   : " + ignoredCount);
        System.out.println("[INFO] Generated keys       : " + registry.size());
        System.out.println("[INFO] Properties generated successfully.");
        System.out.println("[INFO] Properties generated successfully.");
        System.out.println("[INFO] Report generated successfully.");

        printEligibleCandidates(eligibleCandidates);
    }

    private static void printEligibleCandidates(List<MessageCandidate> candidates) {
        System.out.println();
        System.out.println("=== Eligible Candidates ===");
        if (candidates.isEmpty()) {
            System.out.println("(no eligible candidates)");
            return;
        }

        for (MessageCandidate candidate : candidates) {
            System.out.println(
                    candidate.getFilePath()
                            + ":" + candidate.getLineNumber()
                            + " [" + candidate.getType() + "] "
                            + candidate.getI18nKey()
                            + " = " + candidate.getTemplate()
            );
        }
    }

    private static CliConfig parseArgs(String[] args) {
        if (args.length < 1) {
            throw new IllegalArgumentException("Project path wajib diisi.");
        }

        String projectPath = args[0];

        Path outputDir;
        if (args.length >= 2 && !args[1].trim().isEmpty()) {
            outputDir = Paths.get(args[1]);
        } else {
            outputDir = Paths.get(projectPath, "src", "main", "resources");
        }

        List<String> targetLocales;
        if (args.length >= 3 && !args[2].trim().isEmpty()) {
            targetLocales = Arrays.asList(args[2].split("\\s*,\\s*"));
        } else {
            targetLocales = Arrays.asList("en", "id");
        }

        String sourceLocale;
        if (args.length >= 4 && !args[3].trim().isEmpty()) {
            sourceLocale = args[3];
        } else {
            sourceLocale = "en";
        }

        return new CliConfig(projectPath, outputDir, targetLocales, sourceLocale);
    }

    private static void printUsage() {
        System.err.println();
        System.err.println("Usage:");
        System.err.println("  java -jar target/i18n-regex-converter-1.0.0.jar <project_path> [output_dir] [locales] [source_locale]");
        System.err.println();
        System.err.println("Example:");
        System.err.println("  java -jar target/i18n-regex-converter-1.0.0.jar ./examples/sample-project ./output en,id en");
    }

    private static class CliConfig {
        private final String projectPath;
        private final Path outputDir;
        private final List<String> targetLocales;
        private final String sourceLocale;

        private CliConfig(String projectPath, Path outputDir, List<String> targetLocales, String sourceLocale) {
            this.projectPath = projectPath;
            this.outputDir = outputDir;
            this.targetLocales = targetLocales;
            this.sourceLocale = sourceLocale;
        }
    }
}
