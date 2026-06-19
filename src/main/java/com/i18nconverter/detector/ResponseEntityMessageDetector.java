package com.i18nconverter.detector;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class ResponseEntityMessageDetector implements MessageDetector {

    /** Body string literal + HttpStatus. */
    private static final Pattern TWO_ARG_PATTERN = Pattern.compile(
            "new\\s+ResponseEntity\\s*(?:<[^>]*>)?\\s*\\(\\s*" +
            "\"((?:[^\"\\\\]|\\\\.)*)\"" +
            "(?!\\s*\\+)" +
            "\\s*,\\s*HttpStatus\\.([A-Z_][A-Za-z0-9_]*)" +
            "\\s*\\)"
    );

    /** Body string literal + headers + HttpStatus. */
    private static final Pattern THREE_ARG_WITH_HEADERS_PATTERN = Pattern.compile(
            "new\\s+ResponseEntity\\s*(?:<[^>]*>)?\\s*\\(\\s*" +
            "\"((?:[^\"\\\\]|\\\\.)*)\"" +
            "(?!\\s*\\+)" +
            "\\s*,\\s*([A-Za-z_][A-Za-z0-9_]*)" +
            "\\s*,\\s*HttpStatus\\.([A-Z_][A-Za-z0-9_]*)" +
            "\\s*\\)"
    );

    @Override
    public List<MessageCandidate> detect(String filePath, String fileContent) {
        List<MessageCandidate> results = new ArrayList<>();
        List<int[]> consumedRanges = new ArrayList<>();

        results.addAll(matchThreeArgWithHeaders(filePath, fileContent, consumedRanges));
        results.addAll(matchTwoArgPlainString(filePath, fileContent, consumedRanges));

        results.sort((a, b) -> Integer.compare(a.getLineNumber(), b.getLineNumber()));
        return results;
    }

    private List<MessageCandidate> matchTwoArgPlainString(String filePath, String fileContent,
                                                          List<int[]> consumedRanges) {
        List<MessageCandidate> results = new ArrayList<>();
        Matcher matcher = TWO_ARG_PATTERN.matcher(fileContent);

        while (matcher.find()) {
            if (overlapsConsumed(matcher.start(), matcher.end(), consumedRanges)) {
                continue;
            }

            String rawText = unescapeJavaString(matcher.group(1));
            String httpStatus = matcher.group(2);
            if (rawText.trim().isEmpty()) {
                continue;
            }

            MessageCandidate candidate = MessageCandidate.builder(MessageCandidate.CandidateType.RESPONSE_ENTITY_STRING)
                    .filePath(filePath)
                    .lineNumber(computeLineNumber(fileContent, matcher.start()))
                    .originalText(rawText)
                    .template(rawText)
                    .matchedSnippet(matcher.group(0))
                    .extraContext("httpStatus=" + httpStatus)
                    .build();

            results.add(candidate);
            consumedRanges.add(new int[]{matcher.start(), matcher.end()});
        }
        return results;
    }

    private List<MessageCandidate> matchThreeArgWithHeaders(String filePath, String fileContent,
                                                            List<int[]> consumedRanges) {
        List<MessageCandidate> results = new ArrayList<>();
        Matcher matcher = THREE_ARG_WITH_HEADERS_PATTERN.matcher(fileContent);

        while (matcher.find()) {
            String headerVarName = matcher.group(2);
            if ("HttpStatus".equals(headerVarName)) {
                continue;
            }

            String rawText = unescapeJavaString(matcher.group(1));
            String httpStatus = matcher.group(3);
            if (rawText.trim().isEmpty()) {
                continue;
            }

            MessageCandidate candidate = MessageCandidate.builder(MessageCandidate.CandidateType.RESPONSE_ENTITY_STRING)
                    .filePath(filePath)
                    .lineNumber(computeLineNumber(fileContent, matcher.start()))
                    .originalText(rawText)
                    .template(rawText)
                    .matchedSnippet(matcher.group(0))
                    .extraContext("headersVar=" + headerVarName + ",httpStatus=" + httpStatus)
                    .build();

            results.add(candidate);
            consumedRanges.add(new int[]{matcher.start(), matcher.end()});
        }
        return results;
    }

    private boolean overlapsConsumed(int start, int end, List<int[]> consumedRanges) {
        for (int[] range : consumedRanges) {
            if (start < range[1] && end > range[0]) {
                return true;
            }
        }
        return false;
    }

    private int computeLineNumber(String fileContent, int charIndex) {
        int line = 1;
        for (int i = 0; i < charIndex && i < fileContent.length(); i++) {
            if (fileContent.charAt(i) == '\n') {
                line++;
            }
        }
        return line;
    }

    private String unescapeJavaString(String s) {
        return s.replace("\\\"", "\"")
                .replace("\\\\", "\\")
                .replace("\\n", "\n")
                .replace("\\t", "\t");
    }

    @Override
    public String getName() {
        return "ResponseEntityMessageDetector";
    }
}
