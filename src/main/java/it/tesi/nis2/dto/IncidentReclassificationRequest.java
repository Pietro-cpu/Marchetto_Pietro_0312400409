package it.tesi.nis2.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record IncidentReclassificationRequest(
    @NotBlank String taxonomyId,
    @NotBlank String entryCode,
    @NotBlank @Size(min = 10, max = 2000) String reason
) {}
