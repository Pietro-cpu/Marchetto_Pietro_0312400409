
package it.tesi.nis2.controller;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;

import it.tesi.nis2.dto.IncidentChangeResponse;
import it.tesi.nis2.dto.IncidentRequest;
import it.tesi.nis2.dto.IncidentResponse;
import it.tesi.nis2.dto.IncidentAuditResponse;
import it.tesi.nis2.service.IncidentAuditService;
import it.tesi.nis2.service.IncidentService;

/**
 * API della scheda incidente: registrazione, consultazione, modifica tracciata e traccia di audit.
 */
@RestController
@RequestMapping("/api/incidents")
public class IncidentController {

    private final IncidentService service;
    private final IncidentAuditService auditService;

    public IncidentController(IncidentService service, IncidentAuditService auditService) {
        this.service = service;
        this.auditService = auditService;
    }

    /**
     * PUT /api/incidents/{id} - aggiorna i dati dell'incidente. Ogni campo cambiato è registrato
     * nello storico; dopo una trasmissione serve una motivazione.
     */
    @PutMapping("/{id}")
    public IncidentResponse update(
            @PathVariable UUID id,
            @Valid @RequestBody IncidentRequest request) {

        return service.update(id, request);
    }

    /**
     * GET /api/incidents/{id}/changes - storico delle modifiche ai dati dell'incidente.
     */
    @GetMapping("/{id}/changes")
    public List<IncidentChangeResponse> changes(@PathVariable UUID id) {
        return service.changes(id);
    }

    /**
     * GET /api/incidents/{id}/audit-trail - traccia completa: documenti, versioni con hash e verifica
     * di integrità, riclassificazioni.
     */
    @GetMapping("/{id}/audit-trail")
    public IncidentAuditResponse auditTrail(@PathVariable UUID id) {
        return auditService.trail(id);
    }

    /**
     * POST /api/incidents - registra un nuovo incidente (HTTP 201).
     */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public IncidentResponse create(
            @Valid @RequestBody IncidentRequest request) {

        return service.create(request);
    }

    /**
     * GET /api/incidents - elenco degli incidenti.
     */
    @GetMapping
    public List<IncidentResponse> findAll() {
        return service.findAll();
    }

    /**
     * GET /api/incidents/{id} - dettaglio di un incidente.
     */
    @GetMapping("/{id}")
    public IncidentResponse findById(@PathVariable UUID id) {
        return service.findById(id);
    }
}
