package it.tesi.nis2.dto;

import java.time.LocalDateTime;
import java.util.UUID;

import it.tesi.nis2.entity.MappingStatus;
import it.tesi.nis2.entity.TaxonomyDiscrepancy;

public record TaxonomyDiscrepancyResponse(
    UUID id,
    String taxonomyId,
    String sourceReference,
    String categoryName,
    String officialCode,
    String officialDescription,
    MappingStatus mappingStatus,
    String modelElement,
    String adaptation,
    String rationale,
    LocalDateTime createdAt,
    LocalDateTime updatedAt
) {

    public static TaxonomyDiscrepancyResponse fromEntity(
            TaxonomyDiscrepancy discrepancy) {

        var entry = discrepancy.getEntry();
        var category = entry.getCategory();
        var version = category.getTaxonomyVersion();

        return new TaxonomyDiscrepancyResponse(
            discrepancy.getId(),
            version.getTaxonomyId(),
            discrepancy.getSourceReference(),
            category.getName(),
            entry.getEntryCode(),
            entry.getDescription(),
            discrepancy.getMappingStatus(),
            discrepancy.getModelElement(),
            discrepancy.getAdaptation(),
            discrepancy.getRationale(),
            discrepancy.getCreatedAt(),
            discrepancy.getUpdatedAt()
        );
    }
}