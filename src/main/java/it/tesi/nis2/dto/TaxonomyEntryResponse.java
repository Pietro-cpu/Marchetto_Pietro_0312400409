package it.tesi.nis2.dto;

import java.util.UUID;

import it.tesi.nis2.entity.TaxonomyEntry;

/**
 * Valore di un predicato della Tassonomia Cyber ACN.
 */
public record TaxonomyEntryResponse(
    UUID id,
    UUID predicateId,
    String value,
    String expanded,
    String description,
    String colour,
    String externalUuid
) {
    /**
     * Converte l'entità nel formato esposto dalle API.
     */
    public static TaxonomyEntryResponse fromEntity(TaxonomyEntry e) {
        return new TaxonomyEntryResponse(
            e.getId(),
            e.getPredicate().getId(),
            e.getValue(),
            e.getExpanded(),
            e.getDescription(),
            e.getColour(),
            e.getExternalUuid()
        );
    }
}