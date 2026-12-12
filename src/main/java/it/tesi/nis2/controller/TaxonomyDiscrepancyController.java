package it.tesi.nis2.controller;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import jakarta.validation.Valid;

import org.springframework.web.bind.annotation.*;

import it.tesi.nis2.dto.TaxonomyDiscrepancyRequest;
import it.tesi.nis2.dto.TaxonomyDiscrepancyResponse;
import it.tesi.nis2.service.TaxonomyDiscrepancyService;

@RestController
@RequestMapping("/api/normative-taxonomies/{taxonomyId}/discrepancies")
public class TaxonomyDiscrepancyController {

    private final TaxonomyDiscrepancyService service;

    public TaxonomyDiscrepancyController(
            TaxonomyDiscrepancyService service) {
        this.service = service;
    }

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

    @GetMapping
    public List<TaxonomyDiscrepancyResponse> getAll(
            @PathVariable String taxonomyId) {

        return service.findAll(taxonomyId);
    }

    @PutMapping("/{discrepancyId}")
    public TaxonomyDiscrepancyResponse update(
            @PathVariable String taxonomyId,
            @PathVariable UUID discrepancyId,
            @Valid @RequestBody TaxonomyDiscrepancyRequest request) {

        return service.update(discrepancyId, request);
    }
}