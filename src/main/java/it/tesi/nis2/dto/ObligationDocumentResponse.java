package it.tesi.nis2.dto;

import java.time.OffsetDateTime;
import java.util.UUID;

import it.tesi.nis2.entity.ObligationDocument;
import it.tesi.nis2.entity.ObligationDocumentStatus;
import it.tesi.nis2.entity.ObligationType;

public record ObligationDocumentResponse(
    UUID id,
    UUID incidentId,
    ObligationType obligationType,
    ObligationDocumentStatus status,
    OffsetDateTime dueAt,
    OffsetDateTime transmittedAt,
    int latestVersionNumber,
    UUID finalizedVersionId,
    UUID transmittedVersionId,
    Boolean transmittedLate,
    boolean overdue
) {

    public static ObligationDocumentResponse fromEntity(
            ObligationDocument document, OffsetDateTime now) {

        boolean overdue = document.getStatus() != ObligationDocumentStatus.TRANSMITTED
            && document.getDueAt() != null
            && now.isAfter(document.getDueAt());

        return new ObligationDocumentResponse(
            document.getId(),
            document.getIncident().getId(),
            document.getObligationType(),
            document.getStatus(),
            document.getDueAt(),
            document.getTransmittedAt(),
            document.getLatestVersionNumber(),
            document.getFinalizedVersionId(),
            document.getTransmittedVersionId(),
            document.getTransmittedLate(),
            overdue
        );
    }
}
