package it.tesi.nis2.controller;

import java.util.List;
import java.util.UUID;

import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;

import it.tesi.nis2.dto.CyberCatalogResponse;
import it.tesi.nis2.dto.CyberTagResponse;
import it.tesi.nis2.dto.CyberTagsRequest;
import it.tesi.nis2.service.IncidentCyberTagService;

/**
 * Caratterizzazione facoltativa dell'incidente con la Tassonomia Cyber ACN (TC-ACN).
 * <p>
 * Livello controller: traduce le richieste HTTP in chiamate a {@link IncidentCyberTagService},
 * dove si trovano le regole. Gli attributi scelti confluiscono nel campo facoltativo
 * "Caratterizzazione Tassonomia Cyber ACN" di notifica e relazione finale.
 */
@RestController
public class CyberTagController {

    private final IncidentCyberTagService service;

    public CyberTagController(IncidentCyberTagService service) {
        this.service = service;
    }

    /**
     * GET /api/taxonomy/catalog - catalogo completo della TC-ACN (predicati e valori), usato dalle tendine dell'interfaccia.
     */
    @GetMapping("/api/taxonomy/catalog")
    public CyberCatalogResponse catalog() {
        return service.catalog();
    }

    /**
     * GET /api/incidents/{id}/cyber-tags - attributi TC-ACN associati all'incidente.
     */
    @GetMapping("/api/incidents/{id}/cyber-tags")
    public List<CyberTagResponse> tags(@PathVariable UUID id) {
        return service.tags(id);
    }

    /**
     * PUT /api/incidents/{id}/cyber-tags - sostituisce l'intero insieme di attributi dell'incidente
     * con quelli indicati (lista vuota = nessun attributo).
     */
    @PutMapping("/api/incidents/{id}/cyber-tags")
    public List<CyberTagResponse> replace(@PathVariable UUID id,
            @Valid @RequestBody CyberTagsRequest request) {
        return service.replace(id, request.entryIds());
    }
}
