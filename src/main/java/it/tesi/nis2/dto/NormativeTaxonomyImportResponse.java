
package it.tesi.nis2.dto;

public record NormativeTaxonomyImportResponse(
    String taxonomyId,
    int categoriesImported,
    int entriesImported,
    boolean alreadyImported,
    String message
) {}
