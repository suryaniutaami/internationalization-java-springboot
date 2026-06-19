package com.i18nconverter.filter;

import java.util.regex.Pattern;

import com.i18nconverter.detector.MessageCandidate;

/**
 * Mengabaikan AI prompt panjang dan pesan log/debug.
 */
public class LongPromptFilter implements CandidateFilterRule {

    private static final int LONG_STRING_THRESHOLD = 250;
    private static final int MULTI_LINE_THRESHOLD = 3;

    private static final Pattern AI_PROMPT_KEYWORD_PATTERN = Pattern.compile(
            "(?is).*(Analyze this resume|Response structure|" +
            "\\bpros\\b|\\bcons\\b|suggestions|" +
            "you are an? (ai|assistant|expert)|" +
            "act as a|system prompt|" +
            "respond (?:only |strictly )?(?:in|with) json|" +
            "return (?:only |strictly )?(?:a |the )?json|" +
            "given the following resume|based on the resume|" +
            "provide (?:a |your )?(?:detailed )?analysis).*"
    );

    private static final Pattern DEBUG_LOG_CONTEXT_PATTERN = Pattern.compile(
            "(?:System\\.(?:out|err)\\.print(?:ln)?|" +
            "log(?:ger)?\\.(?:trace|debug|info|warn|error)|" +
            "e\\.printStackTrace)\\s*\\("
    );

    @Override
    public void apply(MessageCandidate candidate) {
        String text = candidate.getOriginalText();
        if (text == null) return;

        if (text.length() > LONG_STRING_THRESHOLD) {
            candidate.markIgnored(getName(), "Long string over threshold: " + text.length());
            return;
        }

        if (AI_PROMPT_KEYWORD_PATTERN.matcher(text).matches()) {
            candidate.markIgnored(getName(), "AI prompt keyword detected");
            return;
        }

        long lineBreakCount = text.chars().filter(c -> c == '\n').count();
        if (lineBreakCount >= MULTI_LINE_THRESHOLD) {
            candidate.markIgnored(getName(), "Multi-line long/internal text");
            return;
        }

        String snippet = candidate.getMatchedSnippet();
        if (snippet != null && DEBUG_LOG_CONTEXT_PATTERN.matcher(snippet).find()) {
            candidate.markIgnored(getName(), "Console/debug logging call");
        }
    }

    @Override
    public String getName() {
        return "LongPromptFilter";
    }
}
