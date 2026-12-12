
package it.tesi.nis2.dto;

import jakarta.validation.constraints.NotBlank;

public record IncidentReclassificationRequest(
    @NotBlank String taxonomyId,
    @NotBlank String entryCode,
    @NotBlank String description,
    @NotBlank String reason
) {}
