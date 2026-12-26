package it.tesi.nis2.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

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
    public record CategoryResponse(
            String categoryCode,
            String name,
            int sortOrder,
            List<EntryResponse> entries
    ) {}

    public record EntryResponse(
            String entryCode,
            String description,
            int sortOrder,
            // descrizione breve non ufficiale, se disponibile (taxonomies/summaries)
            String summary
    ) {}
}