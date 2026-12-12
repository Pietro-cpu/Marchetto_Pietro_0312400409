
package it.tesi.nis2.dto;

import jakarta.validation.constraints.NotBlank;

public record IncidentClassificationRequest(
    @NotBlank String taxonomyId,
    @NotBlank String entryCode,
    @NotBlank String description
) {}
