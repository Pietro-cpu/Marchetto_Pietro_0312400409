package it.tesi.nis2.dto;

import java.util.Map;

import jakarta.validation.constraints.NotNull;

public record ObligationDocumentDraftRequest(
    @NotNull Map<String, Object> fields
) {}