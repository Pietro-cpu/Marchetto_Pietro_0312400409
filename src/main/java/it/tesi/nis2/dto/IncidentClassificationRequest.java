package it.tesi.nis2.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Richiesta di classificazione. La descrizione non viene accettata dal client:
 * è copiata dalla voce della tassonomia caricata, così la classificazione
 * resta vincolata alla tassonomia ufficiale.
 */
public record IncidentClassificationRequest(
    @NotBlank String taxonomyId,
    @NotBlank String entryCode
) {}
