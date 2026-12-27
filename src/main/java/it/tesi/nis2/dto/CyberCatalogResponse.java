package it.tesi.nis2.dto;

import java.util.List;
import java.util.UUID;

/**
 * Catalogo della Tassonomia Cyber ACN restituito all'interfaccia: predicati con i rispettivi
 * valori, usati per popolare le tendine della caratterizzazione facoltativa.
 */
public record CyberCatalogResponse(
    UUID versionId,
    String namespace,
    Integer sourceVersion,
    String sourceUrl,
    List<Predicate> predicates
) {
    /**
     * Predicato della TC-ACN (es. "impact") con i suoi valori.
     */
    public record Predicate(String value, String label, List<Entry> entries) {}

    /**
     * Valore selezionabile di un predicato, con descrizione ufficiale.
     */
    public record Entry(UUID id, String value, String label, String description) {}
}
