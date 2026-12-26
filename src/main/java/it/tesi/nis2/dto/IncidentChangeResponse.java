package it.tesi.nis2.dto;

import java.time.OffsetDateTime;
import java.util.UUID;

import it.tesi.nis2.entity.IncidentChange;

public record IncidentChangeResponse(
    UUID id,
    OffsetDateTime changedAt,
    String field,
    String oldValue,
    String newValue,
    String reason,
    boolean afterTransmission
) {
    public static IncidentChangeResponse fromEntity(IncidentChange change) {
        return new IncidentChangeResponse(
            change.getId(),
            change.getChangedAt(),
            change.getFieldName(),
            change.getOldValue(),
            change.getNewValue(),
            change.getReason(),
            change.isAfterTransmission());
    }
}
