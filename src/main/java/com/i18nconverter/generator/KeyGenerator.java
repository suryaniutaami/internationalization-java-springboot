package com.i18nconverter.generator;

import java.util.regex.Pattern;

import com.i18nconverter.detector.MessageCandidate;

/**
 * Menghasilkan key i18n deterministik dari MessageCandidate.
 */
public class KeyGenerator {

    private static final Pattern NON_ALNUM_PATTERN = Pattern.compile("[^a-zA-Z0-9]+");
    private static final Pattern MULTI_UNDERSCORE_PATTERN = Pattern.compile("_+");
    private static final Pattern LEADING_TRAILING_UNDERSCORE_PATTERN = Pattern.compile("^_+|_+$");
    private static final int MAX_SLUG_WORDS = 6;

    public String generateKey(MessageCandidate candidate) {
        switch (candidate.getType()) {
            case ANNOTATION_MESSAGE:
                return generateAnnotationKey(candidate);
            case MAIL_SUBJECT:
                return "msg.email." + slugify(candidate.getTemplate());
            case RESPONSE_ENTITY_STRING:
            case RESPONSE_ENTITY_CONCAT:
            case STRING_FORMAT:
            default:
                return "msg." + slugify(candidate.getTemplate());
        }
    }

    private String generateAnnotationKey(MessageCandidate candidate) {
        String fieldName = extractFieldFromContext(candidate.getExtraContext());
        String constraintWord = guessConstraintWord(candidate.getTemplate());
        if (fieldName != null && !fieldName.isEmpty()) {
            return "msg." + slugify(fieldName) + "." + constraintWord;
        }
        return "msg.validation." + slugify(candidate.getTemplate());
    }

    private String extractFieldFromContext(String extraContext) {
        if (extraContext == null) {
            return null;
        }
        for (String part : extraContext.split(",")) {
            if (part.startsWith("field=")) {
                return part.substring("field=".length());
            }
        }
        return null;
    }

    private String guessConstraintWord(String message) {
        String lower = message.toLowerCase();
        if (lower.contains("must not be empty") || lower.contains("must not be blank") || lower.contains("required")) {
            return "required";
        }
        if (lower.contains("must not be null")) {
            return "required";
        }
        if (lower.contains("already exist") || lower.contains("already taken") || lower.contains("already registered")) {
            return "duplicate";
        }
        if (lower.contains("length") || lower.contains("size") || lower.contains("between")
                || lower.contains("at least") || lower.contains("at most")) {
            return "size";
        }
        if (lower.contains("format")) {
            return "format";
        }
        if (lower.contains("expired")) {
            return "expired";
        }
        return "invalid";
    }

    private String slugify(String text) {
        if (text == null || text.trim().isEmpty()) {
            return "untitled";
        }

        String withoutPlaceholders = text.replaceAll("\\{\\d+}", " ");
        String lower = withoutPlaceholders.toLowerCase();
        String normalized = NON_ALNUM_PATTERN.matcher(lower).replaceAll("_");
        normalized = MULTI_UNDERSCORE_PATTERN.matcher(normalized).replaceAll("_");
        normalized = LEADING_TRAILING_UNDERSCORE_PATTERN.matcher(normalized).replaceAll("");

        if (normalized.isEmpty()) {
            return "untitled";
        }

        String[] words = normalized.split("_");
        if (words.length > MAX_SLUG_WORDS) {
            StringBuilder truncated = new StringBuilder();
            for (int i = 0; i < MAX_SLUG_WORDS; i++) {
                if (i > 0) truncated.append("_");
                truncated.append(words[i]);
            }
            return truncated.toString();
        }

        return normalized;
    }
}
