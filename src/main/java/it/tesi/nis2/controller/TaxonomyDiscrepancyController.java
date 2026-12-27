package it.tesi.nis2.controller;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import jakarta.validation.Valid;

import org.springframework.web.bind.annotation.*;

import it.tesi.nis2.dto.TaxonomyDiscrepancyRequest;
import it.tesi.nis2.dto.TaxonomyDiscrepancyResponse;
import it.tesi.nis2.service.TaxonomyDiscrepancyService;

/**
 * API della tabella delle discrepanze fra tassonomia ufficiale e modello adottato.
 * <p>
 * Per ogni voce ufficiale si registra se si mappa direttamente sul modello oppure quale
 * adattamento è stato scelto e perché (richiesta della traccia).
 */
@RestController
@RequestMapping("/api/normative-taxonomies/{taxonomyId}/discrepancies")
public class TaxonomyDiscrepancyController {

    private final TaxonomyDiscrepancyService service;

    public TaxonomyDiscrepancyController(
            TaxonomyDiscrepancyService service) {
        this.service = service;
    }

    /**
     * POST .../discrepancies/initialize - crea una riga per ogni voce ufficiale non ancora presente.
     */
    @PostMapping("/initialize")
    public Map<String, Object> initialize(
            @PathVariable String taxonomyId) {

        int created = service.initialize(taxonomyId);

        return Map.of(
            "taxonomyId", taxonomyId,
            "recordsCreated", created,
            "message", "Inizializzazione discrepanze completata."
        );
    }

    /**
     * GET .../discrepancies - righe della tabella per la versione indicata.
     */
    @GetMapping
    public List<TaxonomyDiscrepancyResponse> getAll(
            @PathVariable String taxonomyId) {

        return service.findAll(taxonomyId);
    }

    /**
     * PUT .../discrepancies/{discrepancyId} - compila una riga (stato, adattamento, motivazione).
     */
    @PutMapping("/{discrepancyId}")
    public TaxonomyDiscrepancyResponse update(
            @PathVariable String taxonomyId,
            @PathVariable UUID discrepancyId,
            @Valid @RequestBody TaxonomyDiscrepancyRequest request) {

        return service.update(discrepancyId, request);
    }
}