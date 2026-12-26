package it.tesi.nis2.dto;

import java.util.List;
import java.util.UUID;

/** Catalogo della Tassonomia Cyber ACN: predicati e valori, per le tendine dell'interfaccia. */
public record CyberCatalogResponse(
    UUID versionId,
    String namespace,
    Integer sourceVersion,
    String sourceUrl,
    List<Predicate> predicates
) {
    public record Predicate(String value, String label, List<Entry> entries) {}

    public record Entry(UUID id, String value, String label, String description) {}
}
