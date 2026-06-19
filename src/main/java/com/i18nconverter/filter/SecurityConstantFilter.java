package com.i18nconverter.filter;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import java.util.regex.Pattern;

import com.i18nconverter.detector.MessageCandidate;

/**
 * Mengabaikan HTTP method, header, skema autentikasi, role, token, dan encoding.
 */
public class SecurityConstantFilter implements CandidateFilterRule {

    private static final Set<String> HTTP_METHODS = new HashSet<>(Arrays.asList(
            "GET", "POST", "PUT", "DELETE", "PATCH", "OPTIONS", "HEAD", "TRACE", "CONNECT"
    ));

    private static final Set<String> HTTP_HEADER_NAMES = new HashSet<>(Arrays.asList(
            "Authorization", "Set-Cookie", "Cookie", "Content-Type", "Content-Disposition",
            "Content-Length", "Cache-Control", "Accept", "Accept-Language", "Accept-Encoding",
            "X-Requested-With", "X-Forwarded-For", "X-Forwarded-Proto", "X-CSRF-TOKEN",
            "X-XSRF-TOKEN", "Location", "ETag", "If-None-Match", "Origin", "Referer",
            "User-Agent", "WWW-Authenticate", "Access-Control-Allow-Origin",
            "Access-Control-Allow-Methods", "Access-Control-Allow-Headers",
            "Access-Control-Allow-Credentials"
    ));

    private static final Set<String> AUTH_SCHEMES = new HashSet<>(Arrays.asList(
            "Bearer", "Basic", "Digest", "OAuth", "Negotiate"
    ));

    private static final Set<String> COOKIE_SAMESITE_VALUES = new HashSet<>(Arrays.asList(
            "Strict", "Lax", "None"
    ));

    private static final Pattern ROLE_AUTHORITY_PATTERN = Pattern.compile("^(ROLE|SCOPE|AUTHORITY)_[A-Z0-9_]+$");

    private static final Pattern SECURITY_TOKEN_NAME_PATTERN = Pattern.compile(
            "(?i)^(entrypasstoken|accesstoken|refreshtoken|access_token|refresh_token|" +
            "id_token|csrf[-_]?token|xsrf[-_]?token|jwt|jti|sub|iss|aud|exp|iat|nbf|scope|" +
            "session[-_]?id|sessionid)$"
    );

    private static final Pattern ENCODING_PATTERN = Pattern.compile(
            "(?i)^(UTF-8|UTF-16|ISO-8859-1|US-ASCII|gzip|deflate|br|identity|chunked)$"
    );

    @Override
    public void apply(MessageCandidate candidate) {
        String text = candidate.getOriginalText();
        if (text == null) return;
        String trimmed = text.trim();
        if (trimmed.isEmpty()) return;

        if (HTTP_METHODS.contains(trimmed)) {
            candidate.markIgnored(getName(), "HTTP method: " + trimmed);
            return;
        }
        if (HTTP_HEADER_NAMES.contains(trimmed)) {
            candidate.markIgnored(getName(), "HTTP header: " + trimmed);
            return;
        }
        if (AUTH_SCHEMES.contains(trimmed)) {
            candidate.markIgnored(getName(), "Auth scheme: " + trimmed);
            return;
        }
        if (COOKIE_SAMESITE_VALUES.contains(trimmed)) {
            candidate.markIgnored(getName(), "Cookie SameSite value: " + trimmed);
            return;
        }
        if (ROLE_AUTHORITY_PATTERN.matcher(trimmed).matches()) {
            candidate.markIgnored(getName(), "Security role/authority: " + trimmed);
            return;
        }
        if (SECURITY_TOKEN_NAME_PATTERN.matcher(trimmed).matches()) {
            candidate.markIgnored(getName(), "Security token/claim name: " + trimmed);
            return;
        }
        if (ENCODING_PATTERN.matcher(trimmed).matches()) {
            candidate.markIgnored(getName(), "Encoding/transfer constant: " + trimmed);
        }
    }

    @Override
    public String getName() {
        return "SecurityConstantFilter";
    }
}
