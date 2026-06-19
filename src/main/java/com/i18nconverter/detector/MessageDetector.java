package com.i18nconverter.detector;

import java.util.List;

/**
 * Kontrak umum untuk semua detector pola hardcoded text.
 */
public interface MessageDetector {
    List<MessageCandidate> detect(String filePath, String fileContent);
    String getName();
}
