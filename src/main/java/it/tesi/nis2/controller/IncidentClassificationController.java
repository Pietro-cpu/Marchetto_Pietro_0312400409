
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

@RestController
@RequestMapping("/api/incidents/{incidentId}")
public class IncidentClassificationController {

    private final IncidentClassificationService classificationService;

    public IncidentClassificationController(
            IncidentClassificationService classificationService) {
        this.classificationService = classificationService;
    }

    @PostMapping("/classification")
    @ResponseStatus(org.springframework.http.HttpStatus.CREATED)
    public IncidentClassificationResponse assignInitialClassification(
            @PathVariable UUID incidentId,
            @Valid @RequestBody IncidentClassificationRequest request) {

        return IncidentClassificationResponse.fromEntity(
            classificationService.assignInitialClassification(incidentId, request));
    }

    @GetMapping("/classification")
    public IncidentClassificationResponse getCurrentClassification(
            @PathVariable UUID incidentId) {

        return IncidentClassificationResponse.fromEntity(
            classificationService.getCurrentClassification(incidentId));
    }

    @PostMapping("/reclassifications")
    @ResponseStatus(org.springframework.http.HttpStatus.CREATED)
    public IncidentReclassificationResponse reclassify(
            @PathVariable UUID incidentId,
            @Valid @RequestBody IncidentReclassificationRequest request) {

        return IncidentReclassificationResponse.fromEntity(
            classificationService.reclassify(incidentId, request));
    }

    @GetMapping("/reclassifications")
    public List<IncidentReclassificationResponse> getHistory(
            @PathVariable UUID incidentId) {

        return classificationService.getHistory(incidentId).stream()
            .map(IncidentReclassificationResponse::fromEntity)
            .toList();
    }
}
