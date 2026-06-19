package com.i18nconverter.detector;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Mendeteksi subject email yang di-hardcode lewat pemanggilan setSubject(...).
 */
public class MailSubjectDetector implements MessageDetector {

    private static final String STRING_LITERAL_TERM = "\"(?:[^\"\\\\]|\\\\.)*\"";
    private static final String IDENTIFIER_TERM = "[A-Za-z_][A-Za-z0-9_]*(?:\\.[A-Za-z_][A-Za-z0-9_]*(?:\\(\\s*\\))?)*";

    private static final Pattern PLAIN_PATTERN = Pattern.compile(
            "\\.setSubject\\s*\\(\\s*" +
            "\"((?:[^\"\\\\]|\\\\.)*)\"" +
            "(?!\\s*\\+)" +
            "\\s*\\)"
    );

    private static final Pattern CONCAT_PATTERN = Pattern.compile(
            "\\.setSubject\\s*\\(\\s*(" +
            STRING_LITERAL_TERM + "(?:\\s*\\+\\s*(?:" + STRING_LITERAL_TERM + "|" + IDENTIFIER_TERM + "))+" +
            ")\\s*\\)"
    );

    private static final Pattern SINGLE_TERM_PATTERN = Pattern.compile(
            STRING_LITERAL_TERM + "|" + IDENTIFIER_TERM
    );

    @Override
    public List<MessageCandidate> detect(String filePath, String fileContent) {
        List<MessageCandidate> results = new ArrayList<>();
        List<int[]> consumedRanges = new ArrayList<>();

        results.addAll(detectConcatenation(filePath, fileContent, consumedRanges));
        results.addAll(detectPlain(filePath, fileContent, consumedRanges));

        results.sort((a, b) -> Integer.compare(a.getLineNumber(), b.getLineNumber()));
        return results;
    }

    private List<MessageCandidate> detectPlain(String filePath, String fileContent,
                                               List<int[]> consumedRanges) {
        List<MessageCandidate> results = new ArrayList<>();
        Matcher matcher = PLAIN_PATTERN.matcher(fileContent);

        while (matcher.find()) {
            if (overlapsConsumed(matcher.start(), matcher.end(), consumedRanges)) {
                continue;
            }

            String rawText = unescapeJavaString(matcher.group(1));
            if (rawText.trim().isEmpty()) {
                continue;
            }

            MessageCandidate candidate = MessageCandidate.builder(MessageCandidate.CandidateType.MAIL_SUBJECT)
                    .filePath(filePath)
                    .lineNumber(computeLineNumber(fileContent, matcher.start()))
                    .originalText(rawText)
                    .template(rawText)
                    .matchedSnippet(matcher.group(0))
                    .extraContext("variant=plain")
                    .build();

            results.add(candidate);
            consumedRanges.add(new int[]{matcher.start(), matcher.end()});
        }
        return results;
    }

    private List<MessageCandidate> detectConcatenation(String filePath, String fileContent,
                                                       List<int[]> consumedRanges) {
        List<MessageCandidate> results = new ArrayList<>();
        Matcher matcher = CONCAT_PATTERN.matcher(fileContent);

        while (matcher.find()) {
            String chain = matcher.group(1);
            List<String> terms = new ArrayList<>();
            Matcher termMatcher = SINGLE_TERM_PATTERN.matcher(chain);
            while (termMatcher.find()) {
                terms.add(termMatcher.group());
            }

            if (terms.isEmpty() || !isStringLiteral(terms.get(0))) {
                continue;
            }

            StringBuilder templateBuilder = new StringBuilder();
            List<String> arguments = new ArrayList<>();
            int argIndex = 0;

            for (String term : terms) {
                if (isStringLiteral(term)) {
                    templateBuilder.append(unescapeJavaString(stripQuotes(term)));
                } else {
                    templateBuilder.append("{").append(argIndex++).append("}");
                    arguments.add(term);
                }
            }

            MessageCandidate candidate = MessageCandidate.builder(MessageCandidate.CandidateType.MAIL_SUBJECT)
                    .filePath(filePath)
                    .lineNumber(computeLineNumber(fileContent, matcher.start(1)))
                    .originalText(chain)
                    .template(templateBuilder.toString())
                    .arguments(arguments)
                    .matchedSnippet(matcher.group(0))
                    .extraContext("variant=concatenation")
                    .build();

            results.add(candidate);
            consumedRanges.add(new int[]{matcher.start(), matcher.end()});
        }
        return results;
    }

    private boolean isStringLiteral(String term) {
        return term.startsWith("\"") && term.endsWith("\"");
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
        return "MailSubjectDetector";
    }
}
