package it.tesi.nis2.service;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import it.tesi.nis2.config.ClassificationPolicy;
import it.tesi.nis2.dto.IncidentClassificationRequest;
import it.tesi.nis2.dto.IncidentReclassificationRequest;
import it.tesi.nis2.entity.Incident;
import it.tesi.nis2.entity.IncidentClassification;
import it.tesi.nis2.entity.IncidentReclassification;
import it.tesi.nis2.entity.NormativeTaxonomyEntry;
import it.tesi.nis2.entity.ObligationDocumentStatus;
import it.tesi.nis2.entity.ObligationType;
import it.tesi.nis2.repository.IncidentClassificationRepository;
import it.tesi.nis2.repository.IncidentReclassificationRepository;
import it.tesi.nis2.repository.IncidentRepository;
import it.tesi.nis2.repository.NormativeTaxonomyEntryRepository;
import it.tesi.nis2.repository.ObligationDocumentRepository;

/**
 * Classificazione dell'incidente secondo la tassonomia caricata e gestione
 * della riclassificazione tardiva.
 *
 * <p>La classificazione corrente è un puntatore aggiornabile; ogni cambiamento
 * genera un evento {@link IncidentReclassification} append-only che conserva
 * classificazione precedente, nuova, momento, motivazione e riferimento alla
 * versione della notifica 72h eventualmente già trasmessa. I documenti già
 * trasmessi non vengono toccati: la relazione finale espone lo storico.
 */
@Service
public class IncidentClassificationService {

    private final IncidentRepository incidentRepository;
    private final IncidentClassificationRepository classificationRepository;
    private final IncidentReclassificationRepository reclassificationRepository;
    private final ObligationDocumentRepository documentRepository;
    private final NormativeTaxonomyEntryRepository taxonomyEntryRepository;
    private final ClassificationPolicy policy;

    public IncidentClassificationService(
            ClassificationPolicy policy,
            IncidentRepository incidentRepository,
            IncidentClassificationRepository classificationRepository,
            IncidentReclassificationRepository reclassificationRepository,
            ObligationDocumentRepository documentRepository,
            NormativeTaxonomyEntryRepository taxonomyEntryRepository) {

        this.incidentRepository = incidentRepository;
        this.classificationRepository = classificationRepository;
        this.reclassificationRepository = reclassificationRepository;
        this.documentRepository = documentRepository;
        this.taxonomyEntryRepository = taxonomyEntryRepository;
        this.policy = policy;
    }

    /**
     * Prima classificazione dell'incidente. La voce deve esistere nella tassonomia ammessa; il suo
     * testo ufficiale è copiato nella classificazione. Se esiste già una classificazione: HTTP 409
     * (per cambiarla si usa la riclassificazione).
     */
    @Transactional
    public IncidentClassification assignInitialClassification(
            UUID incidentId,
            IncidentClassificationRequest request) {

        Incident incident = getIncident(incidentId);

        if (classificationRepository.findByIncident_Id(incidentId).isPresent()) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "L'incidente possiede già una classificazione: usare la riclassificazione"
            );
        }

        NormativeTaxonomyEntry entry =
            resolveEntry(request.taxonomyId(), request.entryCode());

        IncidentClassification classification = new IncidentClassification();
        classification.setIncident(incident);
        classification.setTaxonomyId(request.taxonomyId());
        classification.setEntryCode(entry.getEntryCode());
        classification.setDescriptionSnapshot(entry.getDescription());
        classification.setClassifiedAt(OffsetDateTime.now());

        return classificationRepository.save(classification);
    }

    /**
     * Riclassificazione: cambia la classificazione corrente e registra l'evento con classificazione
     * precedente, nuova, momento e motivazione.
     * <p>
     * È ammessa anche dopo la trasmissione della notifica 72h (riclassificazione tardiva): in quel caso
     * l'evento registra quale versione della notifica era stata trasmessa, che resta immutata. Non è
     * più ammessa dopo la finalizzazione della relazione finale, perché la relazione deve esporre lo
     * storico completo.
     */
    @Transactional
    public IncidentReclassification reclassify(
            UUID incidentId,
            IncidentReclassificationRequest request) {

        Incident incident = getIncident(incidentId);

        IncidentClassification current = classificationRepository
            .findByIncident_Id(incidentId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Assegnare prima una classificazione iniziale"
            ));

        if (current.getTaxonomyId().equals(request.taxonomyId())
                && current.getEntryCode().equals(request.entryCode())) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "La nuova classificazione coincide con quella corrente"
            );
        }

        // La relazione finale finalizzata o trasmessa "chiude" lo storico delle classificazioni
        boolean finalReportClosed = documentRepository
            .findByIncident_IdAndObligationType(incidentId, ObligationType.FINAL_REPORT)
            .map(d -> d.getStatus() != ObligationDocumentStatus.DRAFT)
            .orElse(false);

        if (finalReportClosed) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "La relazione finale è già stata finalizzata: la classificazione non è più modificabile"
            );
        }

        NormativeTaxonomyEntry entry =
            resolveEntry(request.taxonomyId(), request.entryCode());

        IncidentReclassification event = new IncidentReclassification();

        event.setIncident(incident);

        event.setPreviousTaxonomyId(current.getTaxonomyId());
        event.setPreviousEntryCode(current.getEntryCode());
        event.setPreviousDescription(current.getDescriptionSnapshot());

        event.setNewTaxonomyId(request.taxonomyId());
        event.setNewEntryCode(entry.getEntryCode());
        event.setNewDescription(entry.getDescription());

        event.setReason(request.reason());
        event.setReclassifiedAt(OffsetDateTime.now());

        // Se la notifica 72h è già stata trasmessa si registra il riferimento
        // alla versione trasmessa, che resta immutata.
        documentRepository.findByIncident_IdAndObligationType(
            incidentId,
            ObligationType.NOTIFICATION_72H
        ).filter(document ->
            document.getStatus() == ObligationDocumentStatus.TRANSMITTED
        ).ifPresent(document -> {
            event.setAfterNotificationTransmitted(true);
            event.setNotificationVersionId(document.getTransmittedVersionId());
        });

        // Prima si salva l'evento (append-only), poi si aggiorna la classificazione corrente
        IncidentReclassification savedEvent =
            reclassificationRepository.save(event);

        current.setTaxonomyId(request.taxonomyId());
        current.setEntryCode(entry.getEntryCode());
        current.setDescriptionSnapshot(entry.getDescription());
        current.setClassifiedAt(event.getReclassifiedAt());

        classificationRepository.save(current);

        return savedEvent;
    }

    /**
     * Classificazione corrente dell'incidente; 404 se non è ancora stato classificato.
     */
    @Transactional(readOnly = true)
    public IncidentClassification getCurrentClassification(UUID incidentId) {

        getIncident(incidentId);

        return classificationRepository.findByIncident_Id(incidentId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Classificazione non trovata"
            ));
    }

    /**
     * Storico delle riclassificazioni, dalla più vecchia alla più recente.
     */
    @Transactional(readOnly = true)
    public List<IncidentReclassification> getHistory(UUID incidentId) {

        getIncident(incidentId);

        return reclassificationRepository
            .findByIncident_IdOrderByReclassifiedAtAsc(incidentId);
    }

    /**
     * Vincola la classificazione alla tassonomia ufficiale: la tassonomia deve essere fra quelle
     * ammesse dalla configurazione e la voce deve esistere, in modo univoco, fra quelle caricate.
     * In caso contrario HTTP 422 con il motivo.
     */
    private NormativeTaxonomyEntry resolveEntry(String taxonomyId, String entryCode) {

        if (!policy.isAllowed(taxonomyId)) {
            throw new ResponseStatusException(
                HttpStatus.UNPROCESSABLE_ENTITY,
                "La tassonomia " + taxonomyId + " non è ammessa per la classificazione; ammesse: "
                    + String.join(", ", policy.allowedTaxonomies())
            );
        }

        List<NormativeTaxonomyEntry> matches = taxonomyEntryRepository
            .findByCategory_TaxonomyVersion_TaxonomyIdAndEntryCode(taxonomyId, entryCode);

        if (matches.isEmpty()) {
            throw new ResponseStatusException(
                HttpStatus.UNPROCESSABLE_ENTITY,
                "La voce " + entryCode + " non esiste nella tassonomia " + taxonomyId
            );
        }

        if (matches.size() > 1) {
            throw new ResponseStatusException(
                HttpStatus.UNPROCESSABLE_ENTITY,
                "Il codice " + entryCode + " è ambiguo nella tassonomia " + taxonomyId
            );
        }

        return matches.get(0);
    }

    /**
     * Carica l'incidente o restituisce 404.
     */
    private Incident getIncident(UUID incidentId) {

        return incidentRepository.findById(incidentId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Incidente non trovato"
            ));
    }
}
