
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

@RestController
@RequestMapping("/api/incidents")
public class IncidentController {

    private final IncidentService service;
    private final IncidentAuditService auditService;

    public IncidentController(IncidentService service, IncidentAuditService auditService) {
        this.service = service;
        this.auditService = auditService;
    }

    // Aggiornamento dei dati di un incidente
    @PutMapping("/{id}")
    public IncidentResponse update(
            @PathVariable UUID id,
            @Valid @RequestBody IncidentRequest request) {

        return service.update(id, request);
    }

    // Storico delle modifiche ai dati dell'incidente
    @GetMapping("/{id}/changes")
    public List<IncidentChangeResponse> changes(@PathVariable UUID id) {
        return service.changes(id);
    }

    // Traccia completa: documenti, versioni con hash, riclassificazioni
    @GetMapping("/{id}/audit-trail")
    public IncidentAuditResponse auditTrail(@PathVariable UUID id) {
        return auditService.trail(id);
    }

    // Registrazione di un incidente
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public IncidentResponse create(
            @Valid @RequestBody IncidentRequest request) {

        return service.create(request);
    }

    // Elenco degli incidenti
    @GetMapping
    public List<IncidentResponse> findAll() {
        return service.findAll();
    }

    // Ricerca di un incidente
    @GetMapping("/{id}")
    public IncidentResponse findById(@PathVariable UUID id) {
        return service.findById(id);
    }
}
