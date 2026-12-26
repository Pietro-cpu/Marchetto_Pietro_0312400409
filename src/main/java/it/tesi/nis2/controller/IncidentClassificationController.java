
package it.tesi.nis2.controller;

import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;

import org.springframework.web.bind.annotation.*;

import it.tesi.nis2.dto.IncidentClassificationRequest;
import it.tesi.nis2.dto.IncidentReclassificationRequest;
import it.tesi.nis2.dto.IncidentClassificationResponse;
import it.tesi.nis2.dto.IncidentReclassificationResponse;
import it.tesi.nis2.service.IncidentClassificationService;

/**
 * API di classificazione e riclassificazione di un incidente secondo la tassonomia ammessa.
 * <p>
 * La classificazione iniziale assegna una voce della tassonomia (es. ICP-A-1); la
 * riclassificazione la cambia lasciando traccia dell'evento (classificazione precedente,
 * nuova, momento e motivazione) senza modificare i documenti già trasmessi.
 */
@RestController
@RequestMapping("/api/incidents/{incidentId}")
public class IncidentClassificationController {

    private final IncidentClassificationService classificationService;

    public IncidentClassificationController(
            IncidentClassificationService classificationService) {
        this.classificationService = classificationService;
    }

    /**
     * POST /api/incidents/{incidentId}/classification - prima classificazione dell'incidente.
     */
    @PostMapping("/classification")
    @ResponseStatus(org.springframework.http.HttpStatus.CREATED)
    public IncidentClassificationResponse assignInitialClassification(
            @PathVariable UUID incidentId,
            @Valid @RequestBody IncidentClassificationRequest request) {

        return IncidentClassificationResponse.fromEntity(
            classificationService.assignInitialClassification(incidentId, request));
    }

    /**
     * GET /api/incidents/{incidentId}/classification - classificazione corrente.
     */
    @GetMapping("/classification")
    public IncidentClassificationResponse getCurrentClassification(
            @PathVariable UUID incidentId) {

        return IncidentClassificationResponse.fromEntity(
            classificationService.getCurrentClassification(incidentId));
    }

    /**
     * POST /api/incidents/{incidentId}/reclassifications - cambia la classificazione con motivazione obbligatoria.
     */
    @PostMapping("/reclassifications")
    @ResponseStatus(org.springframework.http.HttpStatus.CREATED)
    public IncidentReclassificationResponse reclassify(
            @PathVariable UUID incidentId,
            @Valid @RequestBody IncidentReclassificationRequest request) {

        return IncidentReclassificationResponse.fromEntity(
            classificationService.reclassify(incidentId, request));
    }

    /**
     * GET /api/incidents/{incidentId}/reclassifications - storico delle riclassificazioni, dalla più vecchia.
     */
    @GetMapping("/reclassifications")
    public List<IncidentReclassificationResponse> getHistory(
            @PathVariable UUID incidentId) {

        return classificationService.getHistory(incidentId).stream()
            .map(IncidentReclassificationResponse::fromEntity)
            .toList();
    }
}
