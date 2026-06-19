package com.i18nconverter.filter;

import java.util.regex.Pattern;

import com.i18nconverter.detector.MessageCandidate;

/**
 * Mengabaikan endpoint, route, dan static resource path.
 */
public class RouteAndEndpointFilter implements CandidateFilterRule {

    private static final Pattern LEADING_SLASH_PATTERN = Pattern.compile("^/.*$");
    private static final Pattern RESOURCE_PREFIX_PATTERN = Pattern.compile(
            "^(classpath:|file:|static/|public/|templates/|META-INF/).*$"
    );
    private static final Pattern STATIC_RESOURCE_EXTENSION_PATTERN = Pattern.compile(
            "(?i).*\\.(html|css|js|png|jpg|jpeg|gif|svg|ico|woff2?|ttf|map)$"
    );
    private static final Pattern PATH_VARIABLE_ONLY_PATTERN = Pattern.compile("^\\{[a-zA-Z_][a-zA-Z0-9_]*}$");

    @Override
    public void apply(MessageCandidate candidate) {
        String text = candidate.getOriginalText();
        if (text == null) return;
        String trimmed = text.trim();
        if (trimmed.isEmpty()) return;

        if (LEADING_SLASH_PATTERN.matcher(trimmed).matches()) {
            candidate.markIgnored(getName(), "Endpoint/route/static path: " + trimmed);
            return;
        }
        if (RESOURCE_PREFIX_PATTERN.matcher(trimmed).matches()) {
            candidate.markIgnored(getName(), "Resource path: " + trimmed);
            return;
        }
        if (STATIC_RESOURCE_EXTENSION_PATTERN.matcher(trimmed).matches()) {
            candidate.markIgnored(getName(), "Static resource file: " + trimmed);
            return;
        }
        if (PATH_VARIABLE_ONLY_PATTERN.matcher(trimmed).matches()) {
            candidate.markIgnored(getName(), "Path variable placeholder: " + trimmed);
        }
    }

    @Override
    public String getName() {
        return "RouteAndEndpointFilter";
    }
}
