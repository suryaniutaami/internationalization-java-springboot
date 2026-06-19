package com.i18nconverter.filter;

import com.i18nconverter.detector.MessageCandidate;

/**
 * Kontrak umum untuk filter string teknis.
 */
public interface CandidateFilterRule {
    void apply(MessageCandidate candidate);
    String getName();
}
