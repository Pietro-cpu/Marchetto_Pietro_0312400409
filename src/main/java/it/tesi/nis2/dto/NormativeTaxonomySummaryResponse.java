package it.tesi.nis2.dto;

import java.time.LocalDate;

/**
 * Riepilogo di una versione di tassonomia normativa per l'elenco dell'interfaccia.
 */
public record NormativeTaxonomySummaryResponse(
        String taxonomyId,
        String title,
        String sourceDocument,
        LocalDate effectiveDate,
        LocalDate acquiredAt,
        // true se ammessa per la classificazione (nis2.classification.taxonomies)
        boolean usableForClassification
) {}