package it.tesi.nis2.dto;

import java.time.OffsetDateTime;
import java.util.UUID;

import it.tesi.nis2.entity.IncidentClassification;

public record IncidentClassificationResponse(
    UUID id,
    UUID incidentId,
    String taxonomyId,
    String entryCode,
    String description,
    OffsetDateTime classifiedAt
) {
    public static IncidentClassificationResponse fromEntity(IncidentClassification c) {
        return new IncidentClassificationResponse(
            c.getId(),
            c.getIncident().getId(),
            c.getTaxonomyId(),
            c.getEntryCode(),
            c.getDescriptionSnapshot(),
            c.getClassifiedAt()
        );
    }
}
