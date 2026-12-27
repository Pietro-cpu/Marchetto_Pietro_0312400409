
package it.tesi.nis2.controller;

import java.util.List;
import java.util.UUID;

import org.springframework.web.bind.annotation.*;

import it.tesi.nis2.dto.*;
import it.tesi.nis2.service.TaxonomyQueryService;

/**
 * API di consultazione della Tassonomia Cyber ACN caricata dal file in formato MISP
 * (versioni, predicati, valori e conteggi).
 */
@RestController
@RequestMapping("/api/taxonomy")
public class TaxonomyController {

    private final TaxonomyQueryService taxonomyService;

    public TaxonomyController(TaxonomyQueryService taxonomyService) {
        this.taxonomyService = taxonomyService;
    }

    /**
     * GET /api/taxonomy/versions - versioni caricate.
     */
    @GetMapping("/versions")
    public List<TaxonomyVersionResponse> getVersions() {
        return taxonomyService.getVersions();
    }

    /**
     * GET /api/taxonomy/versions/{versionId}/predicates - predicati (dimensioni) di una versione.
     */
    @GetMapping("/versions/{versionId}/predicates")
    public List<TaxonomyPredicateResponse> getPredicates(
            @PathVariable UUID versionId) {
        return taxonomyService.getPredicates(versionId);
    }

    /**
     * GET /api/taxonomy/versions/{versionId}/counts - numero di predicati e valori.
     */
    @GetMapping("/versions/{versionId}/counts")
    public TaxonomyQueryService.TaxonomyCountsResponse getCounts(
            @PathVariable UUID versionId) {
        return taxonomyService.getCounts(versionId);
    }

    /**
     * GET /api/taxonomy/predicates/{predicateId}/entries - valori di un predicato.
     */
    @GetMapping("/predicates/{predicateId}/entries")
    public List<TaxonomyEntryResponse> getEntries(
            @PathVariable UUID predicateId) {
        return taxonomyService.getEntries(predicateId);
    }
}
