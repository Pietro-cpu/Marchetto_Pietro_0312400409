package it.tesi.nis2.controller;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import jakarta.validation.Valid;

import org.springframework.web.bind.annotation.*;

import it.tesi.nis2.dto.ObligationDocumentDraftRequest;
import it.tesi.nis2.dto.ObligationDocumentResponse;
import it.tesi.nis2.dto.ObligationDocumentVersionResponse;
import it.tesi.nis2.service.ObligationDocumentService;

@RestController
public class ObligationDocumentController {

    private final ObligationDocumentService service;

    public ObligationDocumentController(
            ObligationDocumentService service) {
        this.service = service;
    }

    @PostMapping("/api/incidents/{incidentId}/obligation-documents")
    public List<ObligationDocumentResponse> create(
            @PathVariable UUID incidentId) {
        return service.createForIncident(incidentId);
    }

    @GetMapping("/api/incidents/{incidentId}/obligation-documents")
    public List<ObligationDocumentResponse> getByIncident(
            @PathVariable UUID incidentId) {
        return service.findByIncident(incidentId);
    }

    @PostMapping("/api/obligation-documents/{documentId}/drafts")
    public ObligationDocumentVersionResponse saveDraft(
            @PathVariable UUID documentId,
            @Valid @RequestBody ObligationDocumentDraftRequest request) {
        return service.saveDraft(documentId, request);
    }

    @PostMapping("/api/obligation-documents/{documentId}/finalize")
    public ObligationDocumentVersionResponse finalizeDocument(
            @PathVariable UUID documentId) {
        return service.finalizeDocument(documentId);
    }

    @PostMapping("/api/obligation-documents/{documentId}/transmit")
    public ObligationDocumentResponse transmit(
            @PathVariable UUID documentId) {
        return service.recordTransmission(documentId);
    }

    @GetMapping("/api/obligation-documents/{documentId}/versions")
    public List<ObligationDocumentVersionResponse> getVersions(
            @PathVariable UUID documentId) {
        return service.findVersions(documentId);
    }
}