package com.i18nconverter.filter;

import java.util.ArrayList;
import java.util.List;

import com.i18nconverter.detector.MessageCandidate;

/**
 * Orchestrator filter kandidat. Kandidat yang tidak di-ignore akan ditandai ELIGIBLE.
 */
public class CandidateFilter {

    private final List<CandidateFilterRule> rules;

    public CandidateFilter() {
        this.rules = new ArrayList<>();
        this.rules.add(new RouteAndEndpointFilter());
        this.rules.add(new SecurityConstantFilter());
        this.rules.add(new UrlAndMimeTypeFilter());
        this.rules.add(new LongPromptFilter());
    }

    public CandidateFilter(List<CandidateFilterRule> customRules) {
        this.rules = new ArrayList<>(customRules);
    }

    public void filter(MessageCandidate candidate) {
        for (CandidateFilterRule rule : rules) {
            rule.apply(candidate);
            if (candidate.isDecided()) {
                return;
            }
        }
        candidate.markEligible();
    }

    public void filterAll(List<MessageCandidate> candidates) {
        for (MessageCandidate candidate : candidates) {
            filter(candidate);
        }
    }

    public List<CandidateFilterRule> getRules() {
        return new ArrayList<>(rules);
    }
}
