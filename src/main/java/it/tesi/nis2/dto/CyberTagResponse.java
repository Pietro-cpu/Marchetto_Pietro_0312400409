package it.tesi.nis2.dto;

import java.time.OffsetDateTime;
import java.util.UUID;

import it.tesi.nis2.entity.IncidentCyberTag;

/**
 * Attributo TC-ACN associato all'incidente, con predicato, valore e forma machinetag MISP.
 */
public record CyberTagResponse(
    UUID entryId,
    String machineTag,
    String predicate,
    String predicateLabel,
    String value,
    String valueLabel,
    OffsetDateTime taggedAt
) {
    /**
     * Converte l'entità nel formato esposto dalle API.
     */
    public static CyberTagResponse fromEntity(IncidentCyberTag tag) {
        return new CyberTagResponse(
            tag.getEntry().getId(),
            tag.machineTag(),
            tag.getEntry().getPredicate().getValue(),
            tag.getEntry().getPredicate().getExpanded(),
            tag.getEntry().getValue(),
            tag.getEntry().getExpanded(),
            tag.getTaggedAt());
    }
}
