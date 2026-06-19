package com.i18nconverter.detector;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Representasi satu kandidat hasil deteksi string user-facing yang berpotensi
 * dieksternalisasi menjadi key i18n.
 */
public class MessageCandidate {

    public enum CandidateType {
        ANNOTATION_MESSAGE,
        RESPONSE_ENTITY_STRING,
        RESPONSE_ENTITY_CONCAT,
        STRING_FORMAT,
        MAIL_SUBJECT
    }

    public enum Status {
        PENDING,
        ELIGIBLE,
        IGNORED
    }

    private final CandidateType type;
    private final String filePath;
    private final int lineNumber;
    private final String originalText;
    private String template;
    private final List<String> arguments = new ArrayList<>();
    private final String matchedSnippet;
    private String i18nKey;
    private Status status = Status.PENDING;
    private String reason;
    private String triggeredBy;
    private String extraContext;

    private MessageCandidate(Builder b) {
        this.type = b.type;
        this.filePath = b.filePath;
        this.lineNumber = b.lineNumber;
        this.originalText = b.originalText;
        this.template = b.template != null ? b.template : b.originalText;
        if (b.arguments != null) {
            this.arguments.addAll(b.arguments);
        }
        this.matchedSnippet = b.matchedSnippet;
        this.extraContext = b.extraContext;
    }

    public static Builder builder(CandidateType type) {
        return new Builder(type);
    }

    public static class Builder {
        private final CandidateType type;
        private String filePath;
        private int lineNumber;
        private String originalText;
        private String template;
        private List<String> arguments;
        private String matchedSnippet;
        private String extraContext;

        private Builder(CandidateType type) {
            this.type = type;
        }

        public Builder filePath(String filePath) {
            this.filePath = filePath;
            return this;
        }

        public Builder lineNumber(int lineNumber) {
            this.lineNumber = lineNumber;
            return this;
        }

        public Builder originalText(String originalText) {
            this.originalText = originalText;
            return this;
        }

        public Builder template(String template) {
            this.template = template;
            return this;
        }

        public Builder arguments(List<String> arguments) {
            this.arguments = arguments;
            return this;
        }

        public Builder matchedSnippet(String matchedSnippet) {
            this.matchedSnippet = matchedSnippet;
            return this;
        }

        public Builder extraContext(String extraContext) {
            this.extraContext = extraContext;
            return this;
        }

        public MessageCandidate build() {
            return new MessageCandidate(this);
        }
    }

    public CandidateType getType() {
        return type;
    }

    public String getFilePath() {
        return filePath;
    }

    public int getLineNumber() {
        return lineNumber;
    }

    public String getOriginalText() {
        return originalText;
    }

    public String getTemplate() {
        return template;
    }

    public void setTemplate(String template) {
        this.template = template;
    }

    public List<String> getArguments() {
        return Collections.unmodifiableList(arguments);
    }

    public String getMatchedSnippet() {
        return matchedSnippet;
    }

    public String getI18nKey() {
        return i18nKey;
    }

    public void setI18nKey(String i18nKey) {
        this.i18nKey = i18nKey;
    }

    public Status getStatus() {
        return status;
    }

    public String getReason() {
        return reason;
    }

    public String getTriggeredBy() {
        return triggeredBy;
    }

    public String getExtraContext() {
        return extraContext;
    }

    public void setExtraContext(String extraContext) {
        this.extraContext = extraContext;
    }

    public void markIgnored(String filterName, String reason) {
        this.status = Status.IGNORED;
        this.triggeredBy = filterName;
        this.reason = reason;
    }

    public void markEligible() {
        if (this.status == Status.PENDING) {
            this.status = Status.ELIGIBLE;
        }
    }

    public boolean isDecided() {
        return this.status == Status.IGNORED;
    }

    @Override
    public String toString() {
        return "MessageCandidate{" +
                "type=" + type +
                ", file='" + filePath + '\'' +
                ", line=" + lineNumber +
                ", original='" + originalText + '\'' +
                ", template='" + template + '\'' +
                ", args=" + arguments +
                ", status=" + status +
                (reason != null ? ", reason='" + reason + '\'' : "") +
                '}';
    }
}
