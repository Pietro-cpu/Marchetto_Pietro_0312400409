
package it.tesi.nis2.controller;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;

import it.tesi.nis2.dto.IncidentRequest;
import it.tesi.nis2.dto.IncidentResponse;
import it.tesi.nis2.service.IncidentService;

@RestController
@RequestMapping("/api/incidents")
public class IncidentController {

    private final IncidentService service;

    public IncidentController(IncidentService service) {
        this.service = service;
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
