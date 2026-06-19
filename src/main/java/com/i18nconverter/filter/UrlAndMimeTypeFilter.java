package com.i18nconverter.filter;

import java.util.regex.Pattern;

import com.i18nconverter.detector.MessageCandidate;

/**
 * Mengabaikan URL, MIME type, dan format tanggal/waktu teknis.
 */
public class UrlAndMimeTypeFilter implements CandidateFilterRule {

    private static final Pattern URL_PATTERN = Pattern.compile(
            "^(https?|ftp|wss?)://\\S+$"
    );

    private static final Pattern MIME_TYPE_PATTERN = Pattern.compile(
            "^[a-zA-Z0-9.+-]+/[a-zA-Z0-9.+-]+(?:\\s*;\\s*[a-zA-Z0-9-]+=[a-zA-Z0-9-]+)?$"
    );

    private static final Pattern DATE_FORMAT_PATTERN = Pattern.compile(
            "^(?:'[^']*'|[yMdHhmsSEazZX]|[-/:., ])+$"
    );

    private static final Pattern DATE_FORMAT_CONFIRMATION_PATTERN = Pattern.compile(
            "(yy|MM|dd|HH|mm|ss|SSS)|[-/:]"
    );

    @Override
    public void apply(MessageCandidate candidate) {
        String text = candidate.getOriginalText();
        if (text == null) return;
        String trimmed = text.trim();
        if (trimmed.isEmpty()) return;

        if (URL_PATTERN.matcher(trimmed).matches()) {
            candidate.markIgnored(getName(), "URL: " + trimmed);
            return;
        }

        if (MIME_TYPE_PATTERN.matcher(trimmed).matches() && trimmed.contains("/") && !trimmed.contains(" ")) {
            candidate.markIgnored(getName(), "MIME type: " + trimmed);
            return;
        }

        if (DATE_FORMAT_PATTERN.matcher(trimmed).matches()
                && DATE_FORMAT_CONFIRMATION_PATTERN.matcher(trimmed).find()
                && trimmed.length() <= 40) {
            candidate.markIgnored(getName(), "Date/time format pattern: " + trimmed);
        }
    }

    @Override
    public String getName() {
        return "UrlAndMimeTypeFilter";
    }
}
