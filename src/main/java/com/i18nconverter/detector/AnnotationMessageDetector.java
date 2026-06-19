package com.i18nconverter.detector;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Mendeteksi pesan hardcoded di dalam validation annotation.
 */
public class AnnotationMessageDetector implements MessageDetector {

    private static final String BUILTIN_ANNOTATIONS =
            "NotBlank|NotNull|NotEmpty|Email|Size|Min|Max|DecimalMin|DecimalMax|" +
            "Pattern|Positive|PositiveOrZero|Negative|NegativeOrZero|" +
            "Past|PastOrPresent|Future|FutureOrPresent|Digits|AssertTrue|AssertFalse|" +
            "Length|Range|URL|CreditCardNumber|SafeHtml";

    private static final Pattern ANNOTATION_PATTERN = Pattern.compile(
            "@(" + BUILTIN_ANNOTATIONS + ")\\s*\\(" +
            "((?:[^()]|\\([^()]*\\))*)" +
            "\\)",
            Pattern.DOTALL
    );

    private static final Pattern MESSAGE_ATTR_PATTERN = Pattern.compile(
            "message\\s*=\\s*\"((?:[^\"\\\\]|\\\\.)*)\""
    );

    private static final Pattern ALREADY_I18N_KEY_PATTERN = Pattern.compile("^\\{[^}]+}$");

    @Override
    public List<MessageCandidate> detect(String filePath, String fileContent) {
        List<MessageCandidate> results = new ArrayList<>();
        String[] lines = fileContent.split("\n", -1);

        Matcher matcher = ANNOTATION_PATTERN.matcher(fileContent);
        while (matcher.find()) {
            String annotationName = matcher.group(1);
            String annotationBody = matcher.group(2);

            Matcher messageMatcher = MESSAGE_ATTR_PATTERN.matcher(annotationBody);
            if (!messageMatcher.find()) {
                continue;
            }

            String rawMessage = messageMatcher.group(1);
            if (ALREADY_I18N_KEY_PATTERN.matcher(rawMessage.trim()).matches()) {
                continue;
            }
            if (rawMessage.trim().isEmpty()) {
                continue;
            }

            int matchStart = matcher.start();
            int lineNumber = computeLineNumber(fileContent, matchStart);
            String fieldOrMethodName = guessFieldName(lines, lineNumber);
            String unescaped = unescapeJavaString(rawMessage);

            MessageCandidate candidate = MessageCandidate.builder(MessageCandidate.CandidateType.ANNOTATION_MESSAGE)
                    .filePath(filePath)
                    .lineNumber(lineNumber)
                    .originalText(unescaped)
                    .template(unescaped)
                    .matchedSnippet(matcher.group(0))
                    .extraContext("annotation=" + annotationName +
                            (fieldOrMethodName != null ? ",field=" + fieldOrMethodName : ""))
                    .build();

            results.add(candidate);
        }

        return results;
    }

    private String guessFieldName(String[] lines, int annotationLine) {
        Pattern fieldDeclPattern = Pattern.compile(
                "(?:private|public|protected)?\\s*[\\w<>\\[\\],\\s]+\\s+(\\w+)\\s*[;,)=]"
        );
        for (int i = Math.max(0, annotationLine - 1); i < Math.min(annotationLine + 3, lines.length); i++) {
            String line = lines[i].trim();
            if (line.startsWith("@")) {
                continue;
            }
            Matcher m = fieldDeclPattern.matcher(line);
            if (m.find()) {
                return m.group(1);
            }
        }
        return null;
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
        return "AnnotationMessageDetector";
    }
}
