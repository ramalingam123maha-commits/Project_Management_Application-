package com.projectflow.integration;

import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TaskReferenceExtractorTest {

    private final TaskReferenceExtractor extractor = new TaskReferenceExtractor();

    @Test
    void findsMultipleCaseInsensitiveReferencesAcrossTexts() {
        Set<Long> ids = extractor.extract("PF", "Fixes pf-12 and PF-7", "feature/PF-12-login", null);
        assertEquals(Set.of(12L, 7L), ids);
    }

    @Test
    void ignoresOtherPrefixesAndPartialWords() {
        assertTrue(extractor.extract("PF", "ABC-5 XPF-9 PF-", "PF9").isEmpty());
    }
}
