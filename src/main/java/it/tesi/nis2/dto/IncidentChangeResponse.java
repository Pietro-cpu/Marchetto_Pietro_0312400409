package it.tesi.nis2.dto;

import java.time.OffsetDateTime;
import java.util.UUID;

import it.tesi.nis2.entity.IncidentChange;

/**
 * Riga dello storico delle modifiche ai dati dell'incidente: campo, valore precedente, nuovo
 * valore, momento, motivazione e se la modifica è avvenuta dopo una trasmissione.
 */
public record IncidentChangeResponse(
    UUID id,
    OffsetDateTime changedAt,
    String field,
    String oldValue,
    String newValue,
    String reason,
    boolean afterTransmission
) {
    /**
     * Converte l'entità nel formato esposto dalle API.
     */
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
