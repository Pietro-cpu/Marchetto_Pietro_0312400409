package it.tesi.nis2.dto;

import java.util.List;
import java.util.UUID;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Insieme completo degli attributi TC-ACN dell'incidente (sostituisce il precedente). */
public record CyberTagsRequest(
    @NotNull @Size(max = 50) List<@NotNull UUID> entryIds
) {}
