package it.tesi.nis2.dto;

import java.util.Map;

import jakarta.validation.constraints.NotNull;

/**
 * Bozza di un documento di adempimento: mappa nome campo → valore dei campi compilati
 * dall'operatore. I campi che provengono dalla scheda incidente o dalla classificazione non
 * si inviano: sono aggiunti dal server.
 */
public record ObligationDocumentDraftRequest(
    @NotNull Map<String, Object> fields
) {}