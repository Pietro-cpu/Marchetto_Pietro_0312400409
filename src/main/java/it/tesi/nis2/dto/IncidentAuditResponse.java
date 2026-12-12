package it.tesi.nis2.dto;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import it.tesi.nis2.entity.IncidentStatus;
import it.tesi.nis2.entity.ObligationDocumentStatus;
import it.tesi.nis2.entity.ObligationType;

/**
 * Fotografia dello stato di un incidente: documenti, versioni con hash e
 * riclassificazioni. Usata per la traccia di esecuzione degli scenari.
 */
public record IncidentAuditResponse(
    UUID incidentId,
    IncidentStatus status,
    Boolean significant,
    IncidentClassificationResponse currentClassification,
    List<DocumentTrail> documents,
    List<IncidentReclassificationResponse> reclassifications
) {

    public record DocumentTrail(
        UUID documentId,
        ObligationType obligationType,
        ObligationDocumentStatus status,
        UUID finalizedVersionId,
        UUID transmittedVersionId,
        OffsetDateTime transmittedAt,
        List<VersionTrail> versions
    ) {}

    public record VersionTrail(
        UUID versionId,
        int versionNumber,
        boolean finalized,
        String contentSha256,
        boolean integrityVerified,
        String taxonomyEntryCode,
        OffsetDateTime createdAt
    ) {}
}
