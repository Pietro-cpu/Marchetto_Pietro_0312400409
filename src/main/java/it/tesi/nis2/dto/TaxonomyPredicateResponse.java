package it.tesi.nis2.dto;

import java.util.UUID;

import it.tesi.nis2.entity.TaxonomyPredicate;

public record TaxonomyPredicateResponse(
    UUID id,
    UUID versionId,
    String value,
    String expanded,
    String externalUuid
) {
    public static TaxonomyPredicateResponse fromEntity(TaxonomyPredicate p) {
        return new TaxonomyPredicateResponse(
            p.getId(),
            p.getTaxonomyVersion().getId(),
            p.getValue(),
            p.getExpanded(),
            p.getExternalUuid()
        );
    }
}