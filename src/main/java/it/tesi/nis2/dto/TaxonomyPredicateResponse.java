package it.tesi.nis2.dto;

import java.util.UUID;

import it.tesi.nis2.entity.TaxonomyPredicate;

/**
 * Predicato della Tassonomia Cyber ACN.
 */
public record TaxonomyPredicateResponse(
    UUID id,
    UUID versionId,
    String value,
    String expanded,
    String externalUuid
) {
    /**
     * Converte l'entità nel formato esposto dalle API.
     */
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