package com.i18nconverter.report;

import java.io.IOException;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import com.i18nconverter.detector.MessageCandidate;

public class ReportGenerator {

    public void generate(List<MessageCandidate> candidates, Path outputDir) throws IOException {
        Files.createDirectories(outputDir);
        writeReport(candidates, outputDir.resolve("conversion-report.txt"));
    }

    private void writeReport(List<MessageCandidate> candidates, Path targetFile) throws IOException {
        int total = candidates.size();
        int eligible = 0;
        int ignored = 0;

        for (MessageCandidate candidate : candidates) {
            if (candidate.getStatus() == MessageCandidate.Status.ELIGIBLE) {
                eligible++;
            } else if (candidate.getStatus() == MessageCandidate.Status.IGNORED) {
                ignored++;
            }
        }

        try (Writer writer = Files.newBufferedWriter(targetFile, StandardCharsets.UTF_8)) {
            writer.write("REGEX-BASED I18N CONVERTER REPORT\n");
            writer.write("==================================\n\n");

            writer.write("SUMMARY\n");
            writer.write("Total candidates : " + total + "\n");
            writer.write("Eligible         : " + eligible + "\n");
            writer.write("Ignored          : " + ignored + "\n\n");

            writer.write("DETECTED USER-FACING TEXT\n");
            writer.write("=========================\n\n");

            int no = 1;
            for (MessageCandidate candidate : candidates) {
                if (candidate.getStatus() != MessageCandidate.Status.ELIGIBLE) {
                    continue;
                }

                writer.write("[" + no + "]\n");
                writer.write("File      : " + safe(candidate.getFilePath()) + "\n");
                writer.write("Line      : " + candidate.getLineNumber() + "\n");
                writer.write("Type      : " + candidate.getType() + "\n");
                writer.write("Pattern   : " + getPatternDescription(candidate) + "\n");
                writer.write("Original  : " + safe(candidate.getOriginalText()) + "\n");
                writer.write("Template  : " + safe(candidate.getTemplate()) + "\n");
                writer.write("Key       : " + safe(candidate.getI18nKey()) + "\n");

                if (!candidate.getArguments().isEmpty()) {
                    writer.write("Arguments : " + candidate.getArguments() + "\n");
                }

                writer.write("----------------------------------\n\n");
                no++;
            }
        }
    }

    private String getPatternDescription(MessageCandidate candidate) {
        switch (candidate.getType()) {
            case RESPONSE_ENTITY_STRING:
                return candidate.getExtraContext() != null
                        && candidate.getExtraContext().contains("headersVar=")
                        ? "ResponseEntity 3 argumen"
                        : "ResponseEntity 2 argumen";

            case RESPONSE_ENTITY_CONCAT:
                return "ResponseEntity concatenation";

            case ANNOTATION_MESSAGE:
                return "Annotation validation message";

            case MAIL_SUBJECT:
                return "Email subject";

            case STRING_FORMAT:
                return "String.format";

            default:
                return candidate.getType().name();
        }
    }

    private String safe(String value) {
        if (value == null) {
            return "-";
        }
        return value.replace("\n", "\\n").replace("\r", "\\r");
    }
}