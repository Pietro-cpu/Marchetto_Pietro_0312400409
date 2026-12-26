package it.tesi.nis2.dto;

import java.time.LocalDate;

public record NormativeTaxonomySummaryResponse(
        String taxonomyId,
        String title,
        String sourceDocument,
        LocalDate effectiveDate,
        LocalDate acquiredAt,
        // true se ammessa per la classificazione (nis2.classification.taxonomies)
        boolean usableForClassification
) {}