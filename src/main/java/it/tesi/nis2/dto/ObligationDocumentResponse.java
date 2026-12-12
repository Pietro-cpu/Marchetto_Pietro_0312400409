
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
    int latestVersionNumber
) {

    public static ObligationDocumentResponse fromEntity(
            ObligationDocument document) {

        return new ObligationDocumentResponse(
            document.getId(),
            document.getIncident().getId(),
            document.getObligationType(),
            document.getStatus(),
            document.getDueAt(),
            document.getTransmittedAt(),
            document.getLatestVersionNumber()
        );
    }
}
