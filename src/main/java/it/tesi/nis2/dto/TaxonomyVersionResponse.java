package it.tesi.nis2.dto;

import java.time.LocalDateTime;
import java.util.UUID;

import it.tesi.nis2.entity.TaxonomyVersion;

public record TaxonomyVersionResponse(
    UUID id,
    String namespace,
    String description,
    Integer sourceVersion,
    String sourceUrl,
    LocalDateTime acquiredAt,
    LocalDateTime importedAt,
    String checksum
) {
    public static TaxonomyVersionResponse fromEntity(TaxonomyVersion v) {
        return new TaxonomyVersionResponse(
            v.getId(), v.getNamespace(), v.getDescription(),
            v.getSourceVersion(), v.getSourceUrl(),
            v.getAcquiredAt(), v.getImportedAt(), v.getChecksum()
        );
    }
}