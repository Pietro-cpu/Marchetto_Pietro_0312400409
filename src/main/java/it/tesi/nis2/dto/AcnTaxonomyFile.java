
package it.tesi.nis2.dto;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Struttura del file {@code machinetag.json} della Tassonomia Cyber ACN in formato MISP,
 * letta con Jackson durante l'importazione. Rispecchia il formato del file sorgente:
 * un elenco di predicati e, per ciascun predicato, l'elenco dei suoi valori.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record AcnTaxonomyFile(
    String namespace,
    String description,
    Integer version,
    List<PredicateGroup> predicates,
    List<ValueGroup> values
) {
    /**
     * Predicato (dimensione della tassonomia) come scritto nel file sorgente.
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record PredicateGroup(
        String value,
        String expanded,
        String uuid
    ) {}

    /**
     * Valori di un predicato, raggruppati per nome del predicato.
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ValueGroup(
        String predicate,
        List<Entry> entry
    ) {}

    /**
     * Singolo valore di un predicato.
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Entry(
        String value,
        String expanded,
        String description,
        String colour,
        String uuid
    ) {}
}
