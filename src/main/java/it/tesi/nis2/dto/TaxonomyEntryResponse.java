package it.tesi.nis2.dto;

import java.util.UUID;

import it.tesi.nis2.entity.TaxonomyEntry;

public record TaxonomyEntryResponse(
    UUID id,
    UUID predicateId,
    String value,
    String expanded,
    String description,
    String colour,
    String externalUuid
) {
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