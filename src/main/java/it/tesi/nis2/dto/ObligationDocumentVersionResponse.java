package it.tesi.nis2.dto;

import java.time.OffsetDateTime;
import java.util.UUID;

import it.tesi.nis2.entity.ObligationDocumentVersion;
import it.tesi.nis2.entity.ObligationType;

/**
 * Versione di un documento: numero, contenuto JSON, hash SHA-256 e se è finalizzata.
 */
public record ObligationDocumentVersionResponse(
    UUID id,
    UUID documentId,
    ObligationType obligationType,
    int versionNumber,
    String content,
    String contentSha256,
    boolean finalized,
    OffsetDateTime createdAt
) {
    /**
     * Converte l'entità nel formato esposto dalle API.
     */
    public static ObligationDocumentVersionResponse fromEntity(
            ObligationDocumentVersion version) {

        return new ObligationDocumentVersionResponse(
            version.getId(),
            version.getDocument().getId(),
            version.getDocument().getObligationType(),
            version.getVersionNumber(),
            version.getContent(),
            version.getContentSha256(),
            version.isFinalized(),
            version.getCreatedAt()
        );
    }
}
