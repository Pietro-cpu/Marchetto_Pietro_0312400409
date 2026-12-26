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

/**
 * API dei documenti di adempimento: pre-notifica (24h), notifica (72h) e relazione finale (1 mese).
 * <p>
 * Ciclo di vita di un documento: bozza (DRAFT, salvabile più volte, ogni salvataggio è una
 * nuova versione) → finalizzato (FINALIZED, dopo la validazione dei campi obbligatori) →
 * trasmesso (TRANSMITTED, immutabile). Le regole sono in {@link ObligationDocumentService}.
 */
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

    /**
     * POST /api/incidents/{incidentId}/obligation-documents - attiva il flusso di notifica: crea i
     * tre documenti in bozza con le scadenze. Rifiutato con 422 se l'incidente non è significativo.
     */
    @PostMapping("/api/incidents/{incidentId}/obligation-documents")
    public List<ObligationDocumentResponse> create(
            @PathVariable UUID incidentId) {
        return service.createForIncident(incidentId);
    }

    /**
     * GET /api/incidents/{incidentId}/obligation-documents - i documenti di adempimento dell'incidente.
     */
    @GetMapping("/api/incidents/{incidentId}/obligation-documents")
    public List<ObligationDocumentResponse> getByIncident(
            @PathVariable UUID incidentId) {
        return service.findByIncident(incidentId);
    }

    /**
     * GET /api/obligation-documents/{documentId}/form - campi del modulo per questo adempimento
     * (obbligatori, facoltativi, valori già noti), generati dal catalogo dei campi.
     */
    @GetMapping("/api/obligation-documents/{documentId}/form")
    public DocumentFormResponse getForm(@PathVariable UUID documentId) {
        return service.getForm(documentId);
    }

    /**
     * POST /api/obligation-documents/{documentId}/drafts - salva una bozza come nuova versione.
     */
    @PostMapping("/api/obligation-documents/{documentId}/drafts")
    public ObligationDocumentVersionResponse saveDraft(
            @PathVariable UUID documentId,
            @Valid @RequestBody ObligationDocumentDraftRequest request) {
        return service.saveDraft(documentId, request);
    }

    /**
     * POST /api/obligation-documents/{documentId}/finalize - finalizza il documento dopo aver
     * verificato tutti i campi obbligatori dell'adempimento.
     */
    @PostMapping("/api/obligation-documents/{documentId}/finalize")
    public ObligationDocumentVersionResponse finalizeDocument(
            @PathVariable UUID documentId) {
        return service.finalizeDocument(documentId);
    }

    /**
     * POST /api/obligation-documents/{documentId}/transmit - registra la trasmissione (simulata)
     * al CSIRT Italia, rispettando l'ordine pre-notifica → notifica → relazione finale.
     */
    @PostMapping("/api/obligation-documents/{documentId}/transmit")
    public ObligationDocumentResponse transmit(
            @PathVariable UUID documentId) {
        return service.recordTransmission(documentId);
    }

    /**
     * GET /api/obligation-documents/{documentId}/versions - tutte le versioni del documento.
     */
    @GetMapping("/api/obligation-documents/{documentId}/versions")
    public List<ObligationDocumentVersionResponse> getVersions(
            @PathVariable UUID documentId) {
        return service.findVersions(documentId);
    }

    /**
     * GET /api/obligation-documents/{documentId}/export?format=pdf|json - esporta la versione
     * trasmessa, o in mancanza quella finalizzata, o l'ultima bozza.
     */
    @GetMapping("/api/obligation-documents/{documentId}/export")
    public ResponseEntity<byte[]> exportDocument(
            @PathVariable UUID documentId,
            @RequestParam(defaultValue = "pdf") String format) {
        return export(service.getExportableVersion(documentId), format);
    }

    /**
     * GET /api/obligation-document-versions/{versionId}/export?format=pdf|json - esporta una
     * versione specifica (utile per confrontare le versioni).
     */
    @GetMapping("/api/obligation-document-versions/{versionId}/export")
    public ResponseEntity<byte[]> exportVersion(
            @PathVariable UUID versionId,
            @RequestParam(defaultValue = "pdf") String format) {
        return export(service.getVersion(versionId), format);
    }

    /**
     * Produce il file nel formato richiesto; un formato diverso da json/pdf è rifiutato con 400.
     */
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

    /**
     * Risposta HTTP con il file; "inline" permette al browser di aprire il PDF in una nuova scheda.
     */
    private static ResponseEntity<byte[]> file(byte[] body, MediaType type, String name) {
        return ResponseEntity.ok()
            .contentType(type)
            .header(HttpHeaders.CONTENT_DISPOSITION,
                ContentDisposition.inline().filename(name).build().toString())
            .body(body);
    }
}
