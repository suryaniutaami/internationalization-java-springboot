package com.i18nconverter.generator;

import java.io.IOException;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

/**
 * Menghasilkan messages.properties dan messages_{locale}.properties.
 */
public class PropertiesGenerator {

    private final String sourceLocale;

    public PropertiesGenerator(String sourceLocale) {
        this.sourceLocale = sourceLocale;
    }

    public PropertiesGenerator() {
        this("en");
    }

    public void generateAll(Map<String, String> i18nMap, List<String> targetLocales, Path outputDir) throws IOException {
        Files.createDirectories(outputDir);
        writePropertiesFile(outputDir.resolve("messages.properties"), i18nMap, false);

        for (String locale : targetLocales) {
            if (locale == null || locale.trim().isEmpty()) {
                continue;
            }
            boolean isSourceLocale = locale.equalsIgnoreCase(sourceLocale);
            Path target = outputDir.resolve("messages_" + locale + ".properties");
            writePropertiesFile(target, i18nMap, !isSourceLocale);
        }
    }

    private void writePropertiesFile(Path targetFile, Map<String, String> i18nMap, boolean needsTodoPrefix) throws IOException {
        try (Writer writer = Files.newBufferedWriter(targetFile, StandardCharsets.UTF_8)) {
            writer.write("# File: " + targetFile.getFileName() + "\n");
            writer.write("# Total keys: " + i18nMap.size() + "\n");
            writer.write("#\n");

            for (Map.Entry<String, String> entry : i18nMap.entrySet()) {
                String key = entry.getKey();
                String value = entry.getValue();
                String finalValue = needsTodoPrefix ? "TODO: " + value : value;

                writer.write(escapePropertiesKey(key));
                writer.write("=");
                writer.write(escapePropertiesValue(finalValue));
                writer.write("\n");
            }
        }
    }

    private String escapePropertiesKey(String key) {
        return key.replace("\\", "\\\\")
                .replace(" ", "\\ ")
                .replace("=", "\\=")
                .replace(":", "\\:");
    }

    private String escapePropertiesValue(String value) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            switch (c) {
                case '\\':
                    sb.append("\\\\");
                    break;
                case '\n':
                    sb.append("\\n");
                    break;
                case '\r':
                    sb.append("\\r");
                    break;
                case '\t':
                    sb.append("\\t");
                    break;
                default:
                    sb.append(c);
            }
        }
        return sb.toString();
    }
}
