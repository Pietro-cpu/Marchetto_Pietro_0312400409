package it.tesi.nis2.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Versione di una tassonomia normativa con tutte le categorie e le voci, e i relativi conteggi.
 */
public record NormativeTaxonomyDetailResponse(
        String taxonomyId,
        String title,
        String sourceDocument,
        String publication,
        LocalDate effectiveDate,
        String annex,
        String sourceUrl,
        LocalDate acquiredAt,
        int categoriesCount,
        int entriesCount,
        List<CategoryResponse> categories
) {
    /**
     * Categoria con le sue voci.
     */
    public record CategoryResponse(
            String categoryCode,
            String name,
            int sortOrder,
            List<EntryResponse> entries
    ) {}

    /**
     * Voce della tassonomia: codice, testo ufficiale e descrizione breve non ufficiale (se presente).
     */
    public record EntryResponse(
            String entryCode,
            String description,
            int sortOrder,
            // descrizione breve non ufficiale, se disponibile (taxonomies/summaries)
            String summary
    ) {}
}