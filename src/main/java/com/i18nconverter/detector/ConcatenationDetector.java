package com.i18nconverter.detector;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Mendeteksi string concatenation sederhana pada argumen pertama ResponseEntity.
 */
public class ConcatenationDetector implements MessageDetector {

    private static final String STRING_LITERAL_TERM = "\"(?:[^\"\\\\]|\\\\.)*\"";
    private static final String IDENTIFIER_TERM = "[A-Za-z_][A-Za-z0-9_]*(?:\\.[A-Za-z_][A-Za-z0-9_]*(?:\\(\\s*\\))?)*";

    private static final Pattern SINGLE_TERM_PATTERN = Pattern.compile(
            STRING_LITERAL_TERM + "|" + IDENTIFIER_TERM
    );

    private static final Pattern RESPONSE_ENTITY_CONTEXT_PATTERN = Pattern.compile(
            "new\\s+ResponseEntity\\s*(?:<[^>]*>)?\\s*\\(\\s*(" +
            STRING_LITERAL_TERM + "(?:\\s*\\+\\s*(?:" + STRING_LITERAL_TERM + "|" + IDENTIFIER_TERM + "))+)" +
            "\\s*,"
    );

    private static final int COMPLEXITY_TERM_THRESHOLD = 6;

    @Override
    public List<MessageCandidate> detect(String filePath, String fileContent) {
        return detectInResponseEntity(filePath, fileContent);
    }

    private List<MessageCandidate> detectInResponseEntity(String filePath, String fileContent) {
        List<MessageCandidate> results = new ArrayList<>();
        List<int[]> consumedRanges = new ArrayList<>();
        Matcher matcher = RESPONSE_ENTITY_CONTEXT_PATTERN.matcher(fileContent);

        while (matcher.find()) {
            if (overlapsConsumed(matcher.start(1), matcher.end(1), consumedRanges)) {
                continue;
            }

            String chain = matcher.group(1);
            List<String> terms = splitTerms(chain);

            if (terms.size() < 2 || terms.size() > COMPLEXITY_TERM_THRESHOLD || !isStringLiteral(terms.get(0))) {
                continue;
            }

            StringBuilder templateBuilder = new StringBuilder();
            List<String> arguments = new ArrayList<>();
            int argIndex = 0;
            boolean valid = true;

            for (String term : terms) {
                if (isStringLiteral(term)) {
                    templateBuilder.append(unescapeJavaString(stripQuotes(term)));
                } else {
                    if (!isSimpleIdentifierOrGetterChain(term)) {
                        valid = false;
                        break;
                    }
                    templateBuilder.append("{").append(argIndex++).append("}");
                    arguments.add(term);
                }
            }

            if (!valid || arguments.isEmpty()) {
                continue;
            }

            MessageCandidate candidate = MessageCandidate.builder(MessageCandidate.CandidateType.RESPONSE_ENTITY_CONCAT)
                    .filePath(filePath)
                    .lineNumber(computeLineNumber(fileContent, matcher.start(1)))
                    .originalText(chain)
                    .template(templateBuilder.toString())
                    .arguments(arguments)
                    .matchedSnippet(matcher.group(0))
                    .extraContext("context=ResponseEntity,termCount=" + terms.size())
                    .build();

            results.add(candidate);
            consumedRanges.add(new int[]{matcher.start(1), matcher.end(1)});
        }

        return results;
    }

    private List<String> splitTerms(String chain) {
        List<String> terms = new ArrayList<>();
        Matcher m = SINGLE_TERM_PATTERN.matcher(chain);
        while (m.find()) {
            terms.add(m.group());
        }
        return terms;
    }

    private boolean isStringLiteral(String term) {
        return term.startsWith("\"") && term.endsWith("\"");
    }

    private boolean isSimpleIdentifierOrGetterChain(String term) {
        List<String> javaKeywords = Arrays.asList(
                "new", "return", "if", "else", "this", "super", "null", "true", "false",
                "class", "instanceof", "throw", "throws"
        );
        String firstSegment = term.split("\\.")[0];
        return !javaKeywords.contains(firstSegment);
    }

    private String stripQuotes(String literal) {
        return literal.substring(1, literal.length() - 1);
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
        return "ConcatenationDetector";
    }
}
