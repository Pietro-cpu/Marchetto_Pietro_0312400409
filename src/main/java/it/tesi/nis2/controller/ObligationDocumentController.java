package it.tesi.nis2.controller;

import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import it.tesi.nis2.dto.DocumentFormResponse;
import it.tesi.nis2.dto.ObligationDocumentDraftRequest;
import it.tesi.nis2.dto.ObligationDocumentResponse;
import it.tesi.nis2.dto.ObligationDocumentVersionResponse;
import it.tesi.nis2.entity.ObligationDocumentVersion;
import it.tesi.nis2.service.DocumentExportService;
import it.tesi.nis2.service.ObligationDocumentService;

@RestController
public class ObligationDocumentController {

    private final ObligationDocumentService service;
    private final DocumentExportService exportService;

    public ObligationDocumentController(
            ObligationDocumentService service,
            DocumentExportService exportService) {
        this.service = service;
        this.exportService = exportService;
    }

    /** Attiva il flusso di notifica (solo per incidenti significativi). */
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

    @GetMapping("/api/obligation-documents/{documentId}/form")
    public DocumentFormResponse getForm(@PathVariable UUID documentId) {
        return service.getForm(documentId);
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

    /** Esporta la versione trasmessa (o finalizzata, o l'ultima bozza). format = json | pdf */
    @GetMapping("/api/obligation-documents/{documentId}/export")
    public ResponseEntity<byte[]> exportDocument(
            @PathVariable UUID documentId,
            @RequestParam(defaultValue = "pdf") String format) {
        return export(service.getExportableVersion(documentId), format);
    }

    /** Esporta una specifica versione. format = json | pdf */
    @GetMapping("/api/obligation-document-versions/{versionId}/export")
    public ResponseEntity<byte[]> exportVersion(
            @PathVariable UUID versionId,
            @RequestParam(defaultValue = "pdf") String format) {
        return export(service.getVersion(versionId), format);
    }

    private ResponseEntity<byte[]> export(ObligationDocumentVersion version, String format) {

        return switch (format.toLowerCase()) {
            case "json" -> file(exportService.toJson(version), MediaType.APPLICATION_JSON,
                DocumentExportService.fileName(version, "json"));
            case "pdf" -> file(exportService.toPdf(version), MediaType.APPLICATION_PDF,
                DocumentExportService.fileName(version, "pdf"));
            default -> throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST, "Formato non supportato: usare json o pdf");
        };
    }

    private static ResponseEntity<byte[]> file(byte[] body, MediaType type, String name) {
        return ResponseEntity.ok()
            .contentType(type)
            .header(HttpHeaders.CONTENT_DISPOSITION,
                ContentDisposition.inline().filename(name).build().toString())
            .body(body);
    }
}
