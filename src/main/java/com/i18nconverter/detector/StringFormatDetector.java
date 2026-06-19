package com.i18nconverter.detector;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Mendeteksi String.format(...) dengan format string literal.
 */
public class StringFormatDetector implements MessageDetector {

    private static final Pattern BASIC_PATTERN = Pattern.compile(
            "String\\.format\\s*\\(\\s*" +
            "\"((?:[^\"\\\\]|\\\\.)*)\"" +
            "\\s*(,\\s*(?:[^()]|\\([^()]*\\))*)?" +
            "\\)"
    );

    private static final Pattern LOCALE_AWARE_PATTERN = Pattern.compile(
            "String\\.format\\s*\\(\\s*" +
            "(Locale\\.[A-Za-z_]+(?:\\(\\s*\\))?|Locale\\.getDefault\\(\\s*\\))" +
            "\\s*,\\s*" +
            "\"((?:[^\"\\\\]|\\\\.)*)\"" +
            "\\s*(,\\s*(?:[^()]|\\([^()]*\\))*)?" +
            "\\)"
    );

    private static final Pattern PRINTF_PLACEHOLDER_PATTERN = Pattern.compile(
            "%%|%(?:\\.\\d+)?[sdfbcxXeEgG]"
    );

    @Override
    public List<MessageCandidate> detect(String filePath, String fileContent) {
        List<MessageCandidate> results = new ArrayList<>();
        List<int[]> consumedRanges = new ArrayList<>();

        results.addAll(detectLocaleAware(filePath, fileContent, consumedRanges));
        results.addAll(detectBasic(filePath, fileContent, consumedRanges));

        results.sort((a, b) -> Integer.compare(a.getLineNumber(), b.getLineNumber()));
        return results;
    }

    private List<MessageCandidate> detectBasic(String filePath, String fileContent,
                                               List<int[]> consumedRanges) {
        List<MessageCandidate> results = new ArrayList<>();
        Matcher matcher = BASIC_PATTERN.matcher(fileContent);

        while (matcher.find()) {
            if (overlapsConsumed(matcher.start(), matcher.end(), consumedRanges)) {
                continue;
            }
            MessageCandidate candidate = buildCandidate(filePath, fileContent, matcher.start(),
                    matcher.group(0), matcher.group(1), matcher.group(2), null);
            if (candidate != null) {
                results.add(candidate);
                consumedRanges.add(new int[]{matcher.start(), matcher.end()});
            }
        }
        return results;
    }

    private List<MessageCandidate> detectLocaleAware(String filePath, String fileContent,
                                                     List<int[]> consumedRanges) {
        List<MessageCandidate> results = new ArrayList<>();
        Matcher matcher = LOCALE_AWARE_PATTERN.matcher(fileContent);

        while (matcher.find()) {
            String localeExpr = matcher.group(1);
            MessageCandidate candidate = buildCandidate(filePath, fileContent, matcher.start(),
                    matcher.group(0), matcher.group(2), matcher.group(3), localeExpr);
            if (candidate != null) {
                results.add(candidate);
                consumedRanges.add(new int[]{matcher.start(), matcher.end()});
            }
        }
        return results;
    }

    private MessageCandidate buildCandidate(String filePath, String fileContent, int matchStart,
                                            String matchedSnippet, String formatLiteral,
                                            String rawArgs, String localeExpr) {
        if (formatLiteral.trim().isEmpty()) {
            return null;
        }

        String unescapedFormat = unescapeJavaString(formatLiteral);
        ConversionResult conversion = convertPlaceholders(unescapedFormat);
        List<String> args = parseArguments(rawArgs);

        if (conversion.placeholderCount != args.size()) {
            return null;
        }

        return MessageCandidate.builder(MessageCandidate.CandidateType.STRING_FORMAT)
                .filePath(filePath)
                .lineNumber(computeLineNumber(fileContent, matchStart))
                .originalText(unescapedFormat)
                .template(conversion.convertedTemplate)
                .arguments(args)
                .matchedSnippet(matchedSnippet)
                .extraContext((localeExpr != null ? "locale=" + localeExpr + "," : "") +
                        "placeholderCount=" + conversion.placeholderCount +
                        ",argCount=" + args.size())
                .build();
    }

    private static class ConversionResult {
        String convertedTemplate;
        int placeholderCount;
    }

    private ConversionResult convertPlaceholders(String formatString) {
        StringBuilder result = new StringBuilder();
        Matcher matcher = PRINTF_PLACEHOLDER_PATTERN.matcher(formatString);
        int lastEnd = 0;
        int argIndex = 0;

        while (matcher.find()) {
            result.append(formatString, lastEnd, matcher.start());
            String token = matcher.group();
            if ("%%".equals(token)) {
                result.append("%");
            } else {
                result.append("{").append(argIndex++).append("}");
            }
            lastEnd = matcher.end();
        }
        result.append(formatString.substring(lastEnd));

        ConversionResult cr = new ConversionResult();
        cr.convertedTemplate = result.toString();
        cr.placeholderCount = argIndex;
        return cr;
    }

    private List<String> parseArguments(String rawArgs) {
        List<String> args = new ArrayList<>();
        if (rawArgs == null) {
            return args;
        }
        String trimmed = rawArgs.trim();
        if (trimmed.startsWith(",")) {
            trimmed = trimmed.substring(1).trim();
        }
        if (trimmed.isEmpty()) {
            return args;
        }

        int depth = 0;
        StringBuilder current = new StringBuilder();
        for (char c : trimmed.toCharArray()) {
            if (c == '(') depth++;
            if (c == ')') depth--;
            if (c == ',' && depth == 0) {
                args.add(current.toString().trim());
                current.setLength(0);
            } else {
                current.append(c);
            }
        }
        if (current.length() > 0) {
            args.add(current.toString().trim());
        }
        return args;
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
        return "StringFormatDetector";
    }
}
