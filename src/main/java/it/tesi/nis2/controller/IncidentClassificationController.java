
package it.tesi.nis2.controller;

import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;

import org.springframework.web.bind.annotation.*;

import it.tesi.nis2.dto.IncidentClassificationRequest;
import it.tesi.nis2.dto.IncidentReclassificationRequest;
import it.tesi.nis2.entity.IncidentClassification;
import it.tesi.nis2.entity.IncidentReclassification;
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
    public IncidentClassification assignInitialClassification(
            @PathVariable UUID incidentId,
            @Valid @RequestBody IncidentClassificationRequest request) {

        return classificationService.assignInitialClassification(
            incidentId, request
        );
    }

    @GetMapping("/classification")
    public IncidentClassification getCurrentClassification(
            @PathVariable UUID incidentId) {

        return classificationService.getCurrentClassification(incidentId);
    }

    @PostMapping("/reclassifications")
    public IncidentReclassification reclassify(
            @PathVariable UUID incidentId,
            @Valid @RequestBody IncidentReclassificationRequest request) {

        return classificationService.reclassify(incidentId, request);
    }

    @GetMapping("/reclassifications")
    public List<IncidentReclassification> getHistory(
            @PathVariable UUID incidentId) {

        return classificationService.getHistory(incidentId);
    }
}
