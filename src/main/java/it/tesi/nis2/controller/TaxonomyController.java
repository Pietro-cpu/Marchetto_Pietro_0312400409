
package it.tesi.nis2.controller;

import java.util.List;
import java.util.UUID;

import org.springframework.web.bind.annotation.*;

import it.tesi.nis2.dto.*;
import it.tesi.nis2.service.TaxonomyQueryService;

@RestController
@RequestMapping("/api/taxonomy")
public class TaxonomyController {

    private final TaxonomyQueryService taxonomyService;

    public TaxonomyController(TaxonomyQueryService taxonomyService) {
        this.taxonomyService = taxonomyService;
    }

    @GetMapping("/versions")
    public List<TaxonomyVersionResponse> getVersions() {
        return taxonomyService.getVersions();
    }

    @GetMapping("/versions/{versionId}/predicates")
    public List<TaxonomyPredicateResponse> getPredicates(
            @PathVariable UUID versionId) {
        return taxonomyService.getPredicates(versionId);
    }

    @GetMapping("/versions/{versionId}/counts")
    public TaxonomyQueryService.TaxonomyCountsResponse getCounts(
            @PathVariable UUID versionId) {
        return taxonomyService.getCounts(versionId);
    }

    @GetMapping("/predicates/{predicateId}/entries")
    public List<TaxonomyEntryResponse> getEntries(
            @PathVariable UUID predicateId) {
        return taxonomyService.getEntries(predicateId);
    }
}
