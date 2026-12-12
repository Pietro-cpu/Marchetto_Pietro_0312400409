
package it.tesi.nis2.service;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import it.tesi.nis2.dto.IncidentClassificationRequest;
import it.tesi.nis2.dto.IncidentReclassificationRequest;
import it.tesi.nis2.entity.Incident;
import it.tesi.nis2.entity.IncidentClassification;
import it.tesi.nis2.entity.IncidentReclassification;
import it.tesi.nis2.entity.ObligationDocument;
import it.tesi.nis2.entity.ObligationDocumentStatus;
import it.tesi.nis2.entity.ObligationType;
import it.tesi.nis2.repository.IncidentClassificationRepository;
import it.tesi.nis2.repository.IncidentReclassificationRepository;
import it.tesi.nis2.repository.IncidentRepository;
import it.tesi.nis2.repository.ObligationDocumentRepository;
import it.tesi.nis2.repository.ObligationDocumentVersionRepository;

@Service
public class IncidentClassificationService {

    private final IncidentRepository incidentRepository;
    private final IncidentClassificationRepository classificationRepository;
    private final IncidentReclassificationRepository reclassificationRepository;
    private final ObligationDocumentRepository documentRepository;
    private final ObligationDocumentVersionRepository versionRepository;

    public IncidentClassificationService(
            IncidentRepository incidentRepository,
            IncidentClassificationRepository classificationRepository,
            IncidentReclassificationRepository reclassificationRepository,
            ObligationDocumentRepository documentRepository,
            ObligationDocumentVersionRepository versionRepository) {

        this.incidentRepository = incidentRepository;
        this.classificationRepository = classificationRepository;
        this.reclassificationRepository = reclassificationRepository;
        this.documentRepository = documentRepository;
        this.versionRepository = versionRepository;
    }

    @Transactional
    public IncidentClassification assignInitialClassification(
            UUID incidentId,
            IncidentClassificationRequest request) {

        Incident incident = getIncident(incidentId);

        if (classificationRepository.findByIncident_Id(incidentId).isPresent()) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "L'incidente possiede già una classificazione iniziale"
            );
        }

        IncidentClassification classification = new IncidentClassification();
        classification.setIncident(incident);
        classification.setTaxonomyId(request.taxonomyId());
        classification.setEntryCode(request.entryCode());
        classification.setDescriptionSnapshot(request.description());
        classification.setClassifiedAt(OffsetDateTime.now());

        return classificationRepository.save(classification);
    }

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

        IncidentReclassification event = new IncidentReclassification();

        event.setIncident(incident);

        event.setPreviousTaxonomyId(current.getTaxonomyId());
        event.setPreviousEntryCode(current.getEntryCode());
        event.setPreviousDescription(current.getDescriptionSnapshot());

        event.setNewTaxonomyId(request.taxonomyId());
        event.setNewEntryCode(request.entryCode());
        event.setNewDescription(request.description());

        event.setReason(request.reason());
        event.setReclassifiedAt(OffsetDateTime.now());

        // Se la notifica 72h è già stata trasmessa,
        // registriamo l'ID della sua ultima versione.
        documentRepository.findByIncident_IdAndObligationType(
            incidentId,
            ObligationType.NOTIFICATION_72H
        ).filter(document ->
            document.getStatus() == ObligationDocumentStatus.TRANSMITTED
        ).ifPresent(document -> {
            versionRepository
                .findTopByDocument_IdOrderByVersionNumberDesc(document.getId())
                .ifPresent(version ->
                    event.setNotificationVersionId(version.getId())
                );
        });

        IncidentReclassification savedEvent =
            reclassificationRepository.save(event);

        // Aggiorniamo la classificazione corrente.
        // Lo storico precedente rimane nella tabella degli eventi.
        current.setTaxonomyId(request.taxonomyId());
        current.setEntryCode(request.entryCode());
        current.setDescriptionSnapshot(request.description());
        current.setClassifiedAt(OffsetDateTime.now());

        classificationRepository.save(current);

        return savedEvent;
    }

    @Transactional(readOnly = true)
    public IncidentClassification getCurrentClassification(UUID incidentId) {

        getIncident(incidentId);

        return classificationRepository.findByIncident_Id(incidentId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Classificazione non trovata"
            ));
    }

    @Transactional(readOnly = true)
    public List<IncidentReclassification> getHistory(UUID incidentId) {

        getIncident(incidentId);

        return reclassificationRepository
            .findByIncident_IdOrderByReclassifiedAtAsc(incidentId);
    }

    private Incident getIncident(UUID incidentId) {

        return incidentRepository.findById(incidentId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Incidente non trovato"
            ));
    }
}
