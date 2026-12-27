package it.tesi.nis2.dto;

import java.time.OffsetDateTime;
import java.util.UUID;

import it.tesi.nis2.entity.IncidentReclassification;

/**
 * Evento di riclassificazione come esposto dalle API: classificazione precedente e nuova,
 * momento, motivazione e riferimento alla notifica già trasmessa.
 */
public record IncidentReclassificationResponse(
    UUID id,
    UUID incidentId,
    String previousTaxonomyId,
    String previousEntryCode,
    String previousDescription,
    String newTaxonomyId,
    String newEntryCode,
    String newDescription,
    String reason,
    OffsetDateTime reclassifiedAt,
    boolean afterNotificationTransmitted,
    UUID notificationVersionId,
    UUID finalReportVersionId
) {
    /**
     * Converte l'entità nel formato esposto dalle API.
     */
    public static IncidentReclassificationResponse fromEntity(IncidentReclassification r) {
        return new IncidentReclassificationResponse(
            r.getId(),
            r.getIncident().getId(),
            r.getPreviousTaxonomyId(),
            r.getPreviousEntryCode(),
            r.getPreviousDescription(),
            r.getNewTaxonomyId(),
            r.getNewEntryCode(),
            r.getNewDescription(),
            r.getReason(),
            r.getReclassifiedAt(),
            r.isAfterNotificationTransmitted(),
            r.getNotificationVersionId(),
            r.getFinalReportVersionId()
        );
    }
}
