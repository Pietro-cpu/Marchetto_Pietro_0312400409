package it.tesi.nis2.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import it.tesi.nis2.dto.NormativeTaxonomyDetailResponse;
import it.tesi.nis2.dto.NormativeTaxonomyDetailResponse.CategoryResponse;
import it.tesi.nis2.dto.NormativeTaxonomyImportResponse;
import it.tesi.nis2.dto.NormativeTaxonomySummaryResponse;
import it.tesi.nis2.service.NormativeTaxonomyImportService;
import it.tesi.nis2.service.NormativeTaxonomyJsonImportService;
import it.tesi.nis2.service.NormativeTaxonomyQueryService;

@RestController
@RequestMapping("/api/normative-taxonomies")
public class NormativeTaxonomyController {

    private final NormativeTaxonomyImportService importService;
    private final NormativeTaxonomyQueryService queryService;
    private final NormativeTaxonomyJsonImportService jsonImportService;
    
    public NormativeTaxonomyController(
            NormativeTaxonomyImportService importService,
            NormativeTaxonomyJsonImportService jsonImportService,
            NormativeTaxonomyQueryService queryService) {
    	this.jsonImportService = jsonImportService;	
        this.importService = importService;
        this.queryService = queryService;
    }
    @PostMapping("/import/{taxonomyKey}")
    public NormativeTaxonomyImportResponse importTaxonomy(
            @PathVariable String taxonomyKey) {

        return jsonImportService.importTaxonomy(taxonomyKey);
    }
    @PostMapping("/dpcm-111-2025/import")
    public NormativeTaxonomyImportResponse importDpcm111() {
        return importService.importDpcm111();
    }

    @GetMapping
    public List<NormativeTaxonomySummaryResponse> getAll() {
        return queryService.findAll();
    }

    @GetMapping("/{taxonomyId}")
    public NormativeTaxonomyDetailResponse getById(
            @PathVariable String taxonomyId) {
        return queryService.findByTaxonomyId(taxonomyId);
    }

    @GetMapping("/{taxonomyId}/categories")
    public List<CategoryResponse> getCategories(
            @PathVariable String taxonomyId) {
        return queryService.findCategories(taxonomyId);
    }

    @GetMapping("/{taxonomyId}/counts")
    public NormativeTaxonomyQueryService.TaxonomyCountsResponse getCounts(
            @PathVariable String taxonomyId) {
        return queryService.getCounts(taxonomyId);
    }
}