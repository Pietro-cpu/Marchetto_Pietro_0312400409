package it.tesi.nis2.dto;

import java.util.List;
import java.util.UUID;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Richiesta di sostituzione degli attributi TC-ACN dell'incidente: contiene l'insieme completo
 * degli identificativi dei valori scelti (massimo 50), che sostituisce il precedente.
 */
public record CyberTagsRequest(
    @NotNull @Size(max = 50) List<@NotNull UUID> entryIds
) {}
