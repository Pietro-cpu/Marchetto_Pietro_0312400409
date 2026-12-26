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
import it.tesi.nis2.service.NormativeTaxonomyJsonImportService;
import it.tesi.nis2.service.NormativeTaxonomyQueryService;

/**
 * API di consultazione delle tassonomie normative (DPCM 111/2025, Allegati 3 e 4 della
 * determinazione ACN 379907/2025, Allegato A della determinazione del 9/2/2026).
 * <p>
 * Le tassonomie sono caricate come dati da file JSON: queste API permettono di vederne
 * versioni, categorie, voci e conteggi senza accedere al database.
 */
@RestController
@RequestMapping("/api/normative-taxonomies")
public class NormativeTaxonomyController {

    private final NormativeTaxonomyQueryService queryService;
    private final NormativeTaxonomyJsonImportService importService;

    public NormativeTaxonomyController(
            NormativeTaxonomyJsonImportService importService,
            NormativeTaxonomyQueryService queryService) {
        this.importService = importService;
        this.queryService = queryService;
    }

    /**
     * POST /api/normative-taxonomies/reload - rilegge la cartella delle tassonomie e importa le
     * versioni nuove, senza riavviare l'applicazione.
     */
    @PostMapping("/reload")
    public List<NormativeTaxonomyImportResponse> reload() {
        return importService.importAll();
    }

    /**
     * GET /api/normative-taxonomies - elenco delle versioni caricate, con l'indicazione di quelle
     * ammesse per la classificazione.
     */
    @GetMapping
    public List<NormativeTaxonomySummaryResponse> getAll() {
        return queryService.findAll();
    }

    /**
     * GET /api/normative-taxonomies/{taxonomyId} - una versione con tutte le categorie e le voci.
     */
    @GetMapping("/{taxonomyId}")
    public NormativeTaxonomyDetailResponse getById(
            @PathVariable String taxonomyId) {
        return queryService.findByTaxonomyId(taxonomyId);
    }

    /**
     * GET /api/normative-taxonomies/{taxonomyId}/categories - categorie e voci della versione.
     */
    @GetMapping("/{taxonomyId}/categories")
    public List<CategoryResponse> getCategories(
            @PathVariable String taxonomyId) {
        return queryService.findCategories(taxonomyId);
    }

    /**
     * GET /api/normative-taxonomies/{taxonomyId}/counts - esito delle query di conteggio di
     * categorie e voci (da riportare nella relazione), con URL e hash della fonte.
     */
    @GetMapping("/{taxonomyId}/counts")
    public NormativeTaxonomyQueryService.TaxonomyCountsResponse getCounts(
            @PathVariable String taxonomyId) {
        return queryService.getCounts(taxonomyId);
    }
}
