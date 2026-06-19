package com.i18nconverter.scanner;

/**
 * Representasi satu source file hasil scan ProjectScanner.
 */
public class SourceFile {

    private final String relativePath;
    private final String absolutePath;
    private final String content;

    public SourceFile(String relativePath, String absolutePath, String content) {
        this.relativePath = relativePath;
        this.absolutePath = absolutePath;
        this.content = content;
    }

    public String getRelativePath() {
        return relativePath;
    }

    public String getAbsolutePath() {
        return absolutePath;
    }

    public String getContent() {
        return content;
    }

    @Override
    public String toString() {
        return "SourceFile{relativePath='" + relativePath + "', sizeChars=" + content.length() + "}";
    }
}
