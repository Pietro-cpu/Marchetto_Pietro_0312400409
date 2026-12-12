package it.tesi.nis2.dto;

import java.time.LocalDate;

public record NormativeTaxonomySummaryResponse(
        String taxonomyId,
        String title,
        String sourceDocument,
        LocalDate effectiveDate,
        LocalDate acquiredAt
) {}