package it.tesi.nis2.service;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import it.tesi.nis2.dto.DocumentFormResponse;
import it.tesi.nis2.dto.ObligationDocumentDraftRequest;
import it.tesi.nis2.dto.ObligationDocumentResponse;
import it.tesi.nis2.dto.ObligationDocumentVersionResponse;
import it.tesi.nis2.dto.SignificanceEvaluationResponse;
import it.tesi.nis2.entity.Incident;
import it.tesi.nis2.entity.IncidentStatus;
import it.tesi.nis2.entity.ObligationDocument;
import it.tesi.nis2.entity.ObligationDocumentStatus;
import it.tesi.nis2.entity.ObligationDocumentVersion;
import it.tesi.nis2.entity.ObligationType;
import it.tesi.nis2.repository.IncidentReclassificationRepository;
import it.tesi.nis2.repository.IncidentRepository;
import it.tesi.nis2.repository.ObligationDocumentRepository;
import it.tesi.nis2.repository.ObligationDocumentVersionRepository;
import it.tesi.nis2.util.Hashing;
import it.tesi.nis2.validation.FieldSource;
import it.tesi.nis2.validation.ObligationDocumentValidator;
import it.tesi.nis2.validation.ObligationField;

/**
 * Ciclo di vita dei documenti di adempimento: pre-notifica (24h), notifica
 * (72h) e relazione finale (1 mese dalla notifica).
 *
 * <pre>
 *   DRAFT ──finalize──▶ FINALIZED ──transmit──▶ TRANSMITTED
 *     ▲ saveDraft (nuova versione)
 * </pre>
 *
 * Vincoli applicati:
 * <ul>
 *   <li>i documenti si creano solo per incidenti significativi;</li>
 *   <li>la finalizzazione richiede tutti i campi obbligatori dell'adempimento;</li>
 *   <li>la trasmissione segue l'ordine pre-notifica → notifica → relazione finale;</li>
 *   <li>ogni salvataggio crea una nuova versione immutabile con hash SHA-256.</li>
 * </ul>
 */
@Service
public class ObligationDocumentService {

    /**
     * Tipo usato da Jackson per rileggere il contenuto JSON di una versione mantenendo l'ordine dei campi.
     */
    private static final TypeReference<LinkedHashMap<String, Object>> MAP_TYPE =
        new TypeReference<>() {};

    private final IncidentRepository incidentRepository;
    private final ObligationDocumentRepository documentRepository;
    private final ObligationDocumentVersionRepository versionRepository;
    private final IncidentReclassificationRepository reclassificationRepository;
    private final SignificanceEvaluationService significanceService;
    private final DocumentContentAssembler assembler;
    private final ObligationDocumentValidator validator;
    private final ObjectMapper objectMapper;
    private final Clock clock;

    public ObligationDocumentService(
            IncidentRepository incidentRepository,
            ObligationDocumentRepository documentRepository,
            ObligationDocumentVersionRepository versionRepository,
            IncidentReclassificationRepository reclassificationRepository,
            SignificanceEvaluationService significanceService,
            DocumentContentAssembler assembler,
            ObligationDocumentValidator validator,
            ObjectMapper objectMapper,
            Clock clock) {

        this.incidentRepository = incidentRepository;
        this.documentRepository = documentRepository;
        this.versionRepository = versionRepository;
        this.reclassificationRepository = reclassificationRepository;
        this.significanceService = significanceService;
        this.assembler = assembler;
        this.validator = validator;
        this.objectMapper = objectMapper;
        this.clock = clock;
    }

    /**
     * Attiva il flusso di notifica: valuta la significatività e, solo se l'incidente è
     * significativo, crea i tre documenti in bozza con i rispettivi termini.
     * <p>
     * {@code noRollbackFor}: se l'incidente è sotto soglia viene sollevata un'eccezione (HTTP 422),
     * ma l'esito della valutazione appena registrato sull'incidente resta salvato.
     * L'operazione è idempotente: richiamarla non duplica i documenti già esistenti.
     */
    @Transactional(noRollbackFor = NotificationFlowNotActivatedException.class)
    public List<ObligationDocumentResponse> createForIncident(UUID incidentId) {

        Incident incident = incidentRepository.findById(incidentId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Incidente non trovato"
            ));

        SignificanceEvaluationResponse evaluation =
            significanceService.evaluateAndRecord(incident);

        // Condizione che attiva il flusso: senza esito positivo nessun documento viene creato
        if (!evaluation.significant()) {
            throw new NotificationFlowNotActivatedException(evaluation);
        }

        OffsetDateTime awarenessTime = incident.getAwareAt();

        if (incident.getStatus() == IncidentStatus.OPEN) {
            incident.setStatus(IncidentStatus.UNDER_ASSESSMENT);
        }

        // Termini dell'art. 25 D.Lgs. 138/2024: 24 e 72 ore dalla presa di conoscenza
        createIfMissing(incident, ObligationType.PRE_NOTIFICATION,
            awarenessTime.plusHours(24));

        createIfMissing(incident, ObligationType.NOTIFICATION_72H,
            awarenessTime.plusHours(72));

        // Il termine della relazione finale decorre dalla trasmissione della notifica
        createIfMissing(incident, ObligationType.FINAL_REPORT, null);

        return findByIncident(incidentId);
    }

    /**
     * Crea il documento di un adempimento solo se non esiste già (al massimo uno per tipo).
     */
    private void createIfMissing(
            Incident incident,
            ObligationType type,
            OffsetDateTime dueAt) {

        if (documentRepository
                .findByIncident_IdAndObligationType(incident.getId(), type)
                .isPresent()) {
            return;
        }

        ObligationDocument document = new ObligationDocument();
        document.setIncident(incident);
        document.setObligationType(type);
        document.setStatus(ObligationDocumentStatus.DRAFT);
        document.setDueAt(dueAt);

        documentRepository.save(document);
    }

    /**
     * Documenti dell'incidente in ordine di adempimento (pre-notifica, notifica, relazione finale),
     * con il tempo residuo calcolato rispetto all'istante corrente.
     */
    @Transactional(readOnly = true)
    public List<ObligationDocumentResponse> findByIncident(UUID incidentId) {

        if (!incidentRepository.existsById(incidentId)) {
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Incidente non trovato"
            );
        }

        OffsetDateTime now = OffsetDateTime.now(clock);

        return documentRepository.findByIncident_Id(incidentId)
            .stream()
            .sorted((a, b) -> a.getObligationType().compareTo(b.getObligationType()))
            .map(d -> ObligationDocumentResponse.fromEntity(d, now))
            .toList();
    }

    /**
     * Salvataggio in bozza: crea una nuova versione del documento.
     * <p>
     * In bozza sono ammessi campi mancanti, mentre sono rifiutati i campi non previsti per
     * l'adempimento o con un tipo errato. Ai campi dell'operatore vengono aggiunti
     * automaticamente i dati della scheda incidente e della classificazione.
     */
    @Transactional
    public ObligationDocumentVersionResponse saveDraft(
            UUID documentId,
            ObligationDocumentDraftRequest request) {

        ObligationDocument document = getDocument(documentId);
        requireStatus(document, ObligationDocumentStatus.DRAFT,
            "Il documento non è più modificabile");

        validator.validateDraft(document.getObligationType(), request.fields());

        Map<String, Object> resolved =
            assembler.resolveFields(document, request.fields());

        return createVersion(document, assembler.buildContent(document, resolved), false);
    }

    /**
     * Finalizzazione: il documento è ricomposto con i dati correnti di incidente e classificazione,
     * validato in modo completo (tutti i campi obbligatori dell'adempimento) e congelato in una
     * nuova versione marcata come finalizzata. Se mancano campi: HTTP 422 con l'elenco.
     */
    @Transactional
    public ObligationDocumentVersionResponse finalizeDocument(UUID documentId) {

        ObligationDocument document = getDocument(documentId);
        requireStatus(document, ObligationDocumentStatus.DRAFT,
            "Il documento è già stato finalizzato");

        ObligationDocumentVersion lastDraft = versionRepository
            .findTopByDocument_IdOrderByVersionNumberDesc(documentId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Salvare almeno una bozza prima di finalizzare"
            ));

        // Si riparte dai soli campi compilati dall'operatore nell'ultima bozza: gli altri sono
        // ricalcolati, così il documento finale riflette i dati più recenti dell'incidente
        Map<String, Object> operatorFields =
            DocumentContentAssembler.operatorFieldsOf(fieldsOf(lastDraft));

        Map<String, Object> resolved = assembler.resolveFields(document, operatorFields);

        validator.validateForFinalization(document.getObligationType(), resolved);

        ObligationDocumentVersionResponse version =
            createVersion(document, assembler.buildContent(document, resolved), true);

        document.setStatus(ObligationDocumentStatus.FINALIZED);
        document.setFinalizedVersionId(version.id());

        // Collega le riclassificazioni alla versione della relazione finale che le espone
        if (document.getObligationType() == ObligationType.FINAL_REPORT) {
            reclassificationRepository
                .findByIncident_IdOrderByReclassifiedAtAsc(document.getIncident().getId())
                .stream()
                .filter(r -> r.getFinalReportVersionId() == null)
                // (così ogni evento di riclassificazione indica in quale relazione finale è riportato)
                .forEach(r -> r.setFinalReportVersionId(version.id()));
        }

        return version;
    }

    /**
     * Registra la trasmissione (simulata) al CSIRT Italia della versione finalizzata.
     * <p>
     * Regole: si trasmette solo un documento finalizzato e solo se l'adempimento precedente è già
     * stato trasmesso. Si registra se la trasmissione è avvenuta oltre il termine. Da questo
     * momento il documento è immutabile.
     */
    @Transactional
    public ObligationDocumentResponse recordTransmission(UUID documentId) {

        ObligationDocument document = getDocument(documentId);
        requireStatus(document, ObligationDocumentStatus.FINALIZED,
            "È possibile registrare la trasmissione solo di un documento finalizzato");

        requirePreviousTransmitted(document);

        OffsetDateTime now = OffsetDateTime.now(clock);

        document.setStatus(ObligationDocumentStatus.TRANSMITTED);
        document.setTransmittedAt(now);
        // La versione trasmessa è quella finalizzata: resterà sempre la stessa, con lo stesso hash
        document.setTransmittedVersionId(document.getFinalizedVersionId());
        document.setTransmittedLate(document.getDueAt() != null && now.isAfter(document.getDueAt()));

        // La relazione finale scade un mese dopo la trasmissione della notifica
        if (document.getObligationType() == ObligationType.NOTIFICATION_72H) {

            documentRepository.findByIncident_IdAndObligationType(
                document.getIncident().getId(),
                ObligationType.FINAL_REPORT
            ).ifPresent(finalReport -> finalReport.setDueAt(now.plusMonths(1)));
        }

        if (document.getObligationType() == ObligationType.FINAL_REPORT) {
            // La trasmissione della relazione finale chiude l'incidente
            document.getIncident().setStatus(IncidentStatus.CLOSED);
        }

        return ObligationDocumentResponse.fromEntity(document, now);
    }

    /**
     * Prepara il modulo guidato dell'adempimento: elenco dei campi previsti, con obbligatorietà e
     * valore già noto.
     * <p>
     * Riuso dei dati: i campi dell'operatore già compilati negli adempimenti precedenti (es.
     * referente e sintesi della pre-notifica) sono proposti nel modulo successivo, indicando da
     * quale adempimento provengono; i campi della scheda incidente e della classificazione sono
     * sempre presi dai dati correnti.
     */
    @Transactional(readOnly = true)
    public DocumentFormResponse getForm(UUID documentId) {

        ObligationDocument document = getDocument(documentId);
        ObligationType type = document.getObligationType();

        Map<String, Object> operatorValues = new LinkedHashMap<>();
        Map<String, ObligationType> reusedFrom = new LinkedHashMap<>();

        // 1) riuso dagli adempimenti precedenti (pre-notifica → notifica → relazione)
        for (ObligationType previous : ObligationType.values()) {

            if (previous.ordinal() >= type.ordinal()) {
                break;
            }

            documentRepository
                .findByIncident_IdAndObligationType(document.getIncident().getId(), previous)
                .flatMap(d -> versionRepository
                    .findTopByDocument_IdOrderByVersionNumberDesc(d.getId()))
                .ifPresent(v -> DocumentContentAssembler.operatorFieldsOf(fieldsOf(v))
                    .forEach((key, value) -> {
                        boolean applicable = ObligationField.byKey(key)
                            .map(f -> f.isApplicableTo(type)).orElse(false);
                        if (applicable && value != null) {
                            operatorValues.put(key, value);
                            reusedFrom.put(key, previous);
                        }
                    }));
        }

        // 2) i valori già salvati nel documento stesso hanno la precedenza
        versionRepository.findTopByDocument_IdOrderByVersionNumberDesc(documentId)
            .ifPresent(v -> DocumentContentAssembler.operatorFieldsOf(fieldsOf(v))
                .forEach((key, value) -> {
                    if (value != null) {
                        operatorValues.put(key, value);
                        reusedFrom.remove(key);
                    }
                }));

        Map<String, Object> resolved = assembler.resolveFields(document, operatorValues);

        List<DocumentFormResponse.FormField> fields = new ArrayList<>();

        for (ObligationField field : ObligationField.applicableTo(type)) {
            fields.add(new DocumentFormResponse.FormField(
                field.getKey(),
                field.getLabel(),
                field.getSource(),
                field.getType(),
                field.requirementFor(type),
                field.getAllowedValues(),
                resolved.get(field.getKey()),
                field.getSource() == FieldSource.OPERATOR ? reusedFrom.get(field.getKey()) : null
            ));
        }

        return new DocumentFormResponse(
            document.getId(),
            document.getIncident().getId(),
            type,
            document.getStatus(),
            document.getDueAt(),
            document.getLatestVersionNumber(),
            document.getStatus() == ObligationDocumentStatus.DRAFT,
            fields,
            validator.collectFinalizationViolations(type, resolved)
        );
    }

    /**
     * Tutte le versioni di un documento, dalla prima all'ultima.
     */
    @Transactional(readOnly = true)
    public List<ObligationDocumentVersionResponse> findVersions(UUID documentId) {

        getDocument(documentId);

        return versionRepository
            .findByDocument_IdOrderByVersionNumber(documentId)
            .stream()
            .map(ObligationDocumentVersionResponse::fromEntity)
            .toList();
    }

    /**
     * Una versione specifica; 404 se non esiste.
     */
    @Transactional(readOnly = true)
    public ObligationDocumentVersion getVersion(UUID versionId) {

        return versionRepository.findById(versionId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Versione non trovata"
            ));
    }

    /**
     * Versione da esportare: quella trasmessa, altrimenti quella finalizzata, altrimenti l'ultima
     * bozza. Se il documento non ha ancora versioni: 404 con un messaggio per l'operatore.
     */
    @Transactional(readOnly = true)
    public ObligationDocumentVersion getExportableVersion(UUID documentId) {

        ObligationDocument document = getDocument(documentId);

        UUID preferred = document.getTransmittedVersionId() != null
            ? document.getTransmittedVersionId()
            : document.getFinalizedVersionId();

        if (preferred != null) {
            return getVersion(preferred);
        }

        return versionRepository.findTopByDocument_IdOrderByVersionNumberDesc(documentId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Il documento non ha ancora versioni: salva almeno una bozza per poterlo esportare"
            ));
    }

    /**
     * Crea e salva una nuova versione con il contenuto in JSON e la sua impronta SHA-256.
     * Le versioni non vengono mai modificate: ogni salvataggio aggiunge una riga.
     */
    private ObligationDocumentVersionResponse createVersion(
            ObligationDocument document,
            Map<String, Object> content,
            boolean finalized) {

        int nextNumber = document.getLatestVersionNumber() + 1;
        String json = objectMapper.writeValueAsString(content);

        ObligationDocumentVersion version = new ObligationDocumentVersion();

        version.setDocument(document);
        version.setVersionNumber(nextNumber);
        version.setContent(json);
        version.setContentSha256(Hashing.sha256(json));
        version.setFinalized(finalized);

        versionRepository.save(version);

        document.setLatestVersionNumber(nextNumber);

        return ObligationDocumentVersionResponse.fromEntity(version);
    }

    /**
     * Estrae la mappa dei campi dal contenuto JSON di una versione.
     */
    @SuppressWarnings("unchecked")
    private Map<String, Object> fieldsOf(ObligationDocumentVersion version) {

        Map<String, Object> content = objectMapper.readValue(version.getContent(), MAP_TYPE);
        Object fields = content.get("fields");

        return fields instanceof Map<?, ?> map
            ? (Map<String, Object>) map
            : Map.of();
    }

    /**
     * Impone l'ordine di trasmissione: la notifica richiede la pre-notifica già trasmessa, la
     * relazione finale richiede la notifica già trasmessa (altrimenti HTTP 409).
     */
    private void requirePreviousTransmitted(ObligationDocument document) {

        ObligationType type = document.getObligationType();

        if (type == ObligationType.PRE_NOTIFICATION) {
            return;
        }

        ObligationType previous = ObligationType.values()[type.ordinal() - 1];

        boolean transmitted = documentRepository
            .findByIncident_IdAndObligationType(document.getIncident().getId(), previous)
            .map(d -> d.getStatus() == ObligationDocumentStatus.TRANSMITTED)
            .orElse(false);

        if (!transmitted) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Trasmettere prima l'adempimento " + previous
            );
        }
    }

    /**
     * Verifica che il documento sia nello stato atteso, altrimenti HTTP 409 con il messaggio indicato.
     */
    private static void requireStatus(
            ObligationDocument document,
            ObligationDocumentStatus expected,
            String message) {

        if (document.getStatus() != expected) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, message);
        }
    }

    /**
     * Carica il documento o restituisce 404.
     */
    private ObligationDocument getDocument(UUID documentId) {

        return documentRepository.findById(documentId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Documento non trovato"
            ));
    }
}
