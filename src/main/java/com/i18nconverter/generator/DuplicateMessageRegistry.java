package com.i18nconverter.generator;

import java.util.LinkedHashMap;
import java.util.Map;

import com.i18nconverter.detector.MessageCandidate;

/**
 * Registry key -> template sekaligus deduplikasi template -> key.
 */
public class DuplicateMessageRegistry {

    private final Map<String, String> keyToTemplate = new LinkedHashMap<>();
    private final Map<String, String> templateToKey = new LinkedHashMap<>();

    public String register(String proposedKey, MessageCandidate candidate) {
        String template = candidate.getTemplate();
        if (templateToKey.containsKey(template)) {
            return templateToKey.get(template);
        }

        String finalKey = resolveUniqueKey(proposedKey);
        keyToTemplate.put(finalKey, template);
        templateToKey.put(template, finalKey);
        return finalKey;
    }

    private String resolveUniqueKey(String proposedKey) {
        if (!keyToTemplate.containsKey(proposedKey)) {
            return proposedKey;
        }
        int suffix = 2;
        String candidateKey;
        do {
            candidateKey = proposedKey + "_" + suffix;
            suffix++;
        } while (keyToTemplate.containsKey(candidateKey));
        return candidateKey;
    }

    public boolean containsKey(String key) {
        return keyToTemplate.containsKey(key);
    }

    public Map<String, String> getAllEntries() {
        return new LinkedHashMap<>(keyToTemplate);
    }

    public int size() {
        return keyToTemplate.size();
    }
}
