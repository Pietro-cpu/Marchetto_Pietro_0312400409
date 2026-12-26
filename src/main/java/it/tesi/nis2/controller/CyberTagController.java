package it.tesi.nis2.controller;

import java.util.List;
import java.util.UUID;

import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;

import it.tesi.nis2.dto.CyberCatalogResponse;
import it.tesi.nis2.dto.CyberTagResponse;
import it.tesi.nis2.dto.CyberTagsRequest;
import it.tesi.nis2.service.IncidentCyberTagService;

/** Caratterizzazione facoltativa con la Tassonomia Cyber ACN. */
@RestController
public class CyberTagController {

    private final IncidentCyberTagService service;

    public CyberTagController(IncidentCyberTagService service) {
        this.service = service;
    }

    @GetMapping("/api/taxonomy/catalog")
    public CyberCatalogResponse catalog() {
        return service.catalog();
    }

    @GetMapping("/api/incidents/{id}/cyber-tags")
    public List<CyberTagResponse> tags(@PathVariable UUID id) {
        return service.tags(id);
    }

    @PutMapping("/api/incidents/{id}/cyber-tags")
    public List<CyberTagResponse> replace(@PathVariable UUID id,
            @Valid @RequestBody CyberTagsRequest request) {
        return service.replace(id, request.entryIds());
    }
}
