package it.tesi.nis2.dto;

import java.time.LocalDateTime;
import java.util.UUID;

import it.tesi.nis2.entity.ObligationDocumentVersion;

public record ObligationDocumentVersionResponse(
    UUID id,
    int versionNumber,
    String content,
    boolean finalized,
    LocalDateTime createdAt
) {
    public static ObligationDocumentVersionResponse fromEntity(
            ObligationDocumentVersion version) {

        return new ObligationDocumentVersionResponse(
            version.getId(),
            version.getVersionNumber(),
            version.getContent(),
            version.isFinalized(),
            version.getCreatedAt()
        );
    }
}