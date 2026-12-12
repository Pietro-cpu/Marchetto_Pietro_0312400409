
package it.tesi.nis2.service;

import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.fasterxml.jackson.databind.ObjectMapper;

import it.tesi.nis2.dto.ObligationDocumentDraftRequest;
import it.tesi.nis2.dto.ObligationDocumentResponse;
import it.tesi.nis2.dto.ObligationDocumentVersionResponse;
import it.tesi.nis2.entity.Incident;
import it.tesi.nis2.entity.ObligationDocument;
import it.tesi.nis2.entity.ObligationDocumentStatus;
import it.tesi.nis2.entity.ObligationDocumentVersion;
import it.tesi.nis2.entity.ObligationType;
import it.tesi.nis2.repository.IncidentRepository;
import it.tesi.nis2.repository.ObligationDocumentRepository;
import it.tesi.nis2.repository.ObligationDocumentVersionRepository;

@Service
public class ObligationDocumentService {

    private final IncidentRepository incidentRepository;
    private final ObligationDocumentRepository documentRepository;
    private final ObligationDocumentVersionRepository versionRepository;
    private final ObjectMapper objectMapper;

    public ObligationDocumentService(
            IncidentRepository incidentRepository,
            ObligationDocumentRepository documentRepository,
            ObligationDocumentVersionRepository versionRepository,
            ObjectMapper objectMapper) {

        this.incidentRepository = incidentRepository;
        this.documentRepository = documentRepository;
        this.versionRepository = versionRepository;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public List<ObligationDocumentResponse> createForIncident(UUID incidentId) {

        Incident incident = incidentRepository.findById(incidentId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Incidente non trovato"
            ));

        OffsetDateTime awarenessTime = incident.getAwareAt();

        if (awarenessTime == null) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "La data di conoscenza dell'incidente è obbligatoria"
            );
        }

        createIfMissing(
            incident,
            ObligationType.PRE_NOTIFICATION,
            awarenessTime.plusHours(24)
        );

        createIfMissing(
            incident,
            ObligationType.NOTIFICATION_72H,
            awarenessTime.plusHours(72)
        );

        createIfMissing(
            incident,
            ObligationType.FINAL_REPORT,
            null
        );

        return documentRepository.findByIncident_Id(incidentId)
            .stream()
            .map(ObligationDocumentResponse::fromEntity)
            .toList();
    }

    private void createIfMissing(
            Incident incident,
            ObligationType type,
            OffsetDateTime dueAt) {

        if (documentRepository
                .findByIncident_IdAndObligationType(
                    incident.getId(), type
                ).isPresent()) {
            return;
        }

        ObligationDocument document = new ObligationDocument();
        document.setIncident(incident);
        document.setObligationType(type);
        document.setStatus(ObligationDocumentStatus.DRAFT);
        document.setDueAt(dueAt);

        documentRepository.save(document);
    }

    @Transactional(readOnly = true)
    public List<ObligationDocumentResponse> findByIncident(UUID incidentId) {

        if (!incidentRepository.existsById(incidentId)) {
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Incidente non trovato"
            );
        }

        return documentRepository.findByIncident_Id(incidentId)
            .stream()
            .map(ObligationDocumentResponse::fromEntity)
            .toList();
    }

    @Transactional
    public ObligationDocumentVersionResponse saveDraft(
            UUID documentId,
            ObligationDocumentDraftRequest request) {

        ObligationDocument document = getDocument(documentId);

        if (document.getStatus() != ObligationDocumentStatus.DRAFT) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Il documento non è più modificabile"
            );
        }

        Map<String, Object> content = buildContent(
            document.getIncident(),
            request.fields()
        );

        return createVersion(document, content, false);
    }

    @Transactional
    public ObligationDocumentVersionResponse finalizeDocument(UUID documentId) {

        ObligationDocument document = getDocument(documentId);

        if (document.getStatus() != ObligationDocumentStatus.DRAFT) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Il documento è già stato finalizzato"
            );
        }

        ObligationDocumentVersion previous =
            versionRepository
                .findTopByDocument_IdOrderByVersionNumberDesc(documentId)
                .orElseThrow(() -> new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Salvare almeno una bozza prima di finalizzare"
                ));

        try {
            Map<String, Object> content = objectMapper.readValue(
                previous.getContent(),
                objectMapper.getTypeFactory().constructMapType(
                    LinkedHashMap.class,
                    String.class,
                    Object.class
                )
            );

            ObligationDocumentVersionResponse response =
                createVersion(document, content, true);

            document.setStatus(ObligationDocumentStatus.FINALIZED);
            documentRepository.save(document);

            return response;

        } catch (Exception e) {
            throw new IllegalStateException(
                "Errore nella finalizzazione del documento", e
            );
        }
    }

    @Transactional
    public ObligationDocumentResponse recordTransmission(UUID documentId) {

        ObligationDocument document = getDocument(documentId);

        if (document.getStatus() != ObligationDocumentStatus.FINALIZED) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "È possibile registrare la trasmissione solo di un documento finalizzato"
            );
        }

        document.setStatus(ObligationDocumentStatus.TRANSMITTED);
        document.setTransmittedAt(OffsetDateTime.now());

        documentRepository.save(document);

        if (document.getObligationType() == ObligationType.NOTIFICATION_72H) {

            documentRepository.findByIncident_IdAndObligationType(
                document.getIncident().getId(),
                ObligationType.FINAL_REPORT
            ).ifPresent(finalReport -> {

                finalReport.setDueAt(
                    document.getTransmittedAt().plusMonths(1)
                );

                documentRepository.save(finalReport);
            });
        }

        return ObligationDocumentResponse.fromEntity(document);
    }

    @Transactional(readOnly = true)
    public List<ObligationDocumentVersionResponse> findVersions(
            UUID documentId) {

        getDocument(documentId);

        return versionRepository
            .findByDocument_IdOrderByVersionNumber(documentId)
            .stream()
            .map(ObligationDocumentVersionResponse::fromEntity)
            .toList();
    }

    private ObligationDocumentVersionResponse createVersion(
            ObligationDocument document,
            Map<String, Object> content,
            boolean finalized) {

        try {
            int nextNumber = document.getLatestVersionNumber() + 1;

            ObligationDocumentVersion version =
                new ObligationDocumentVersion();

            version.setDocument(document);
            version.setVersionNumber(nextNumber);
            version.setContent(objectMapper.writeValueAsString(content));
            version.setFinalized(finalized);

            versionRepository.save(version);

            document.setLatestVersionNumber(nextNumber);
            documentRepository.save(document);

            return ObligationDocumentVersionResponse.fromEntity(version);

        } catch (Exception e) {
            throw new IllegalStateException(
                "Errore durante il salvataggio della versione", e
            );
        }
    }

    private Map<String, Object> buildContent(
            Incident incident,
            Map<String, Object> fields) {

        Map<String, Object> content = new LinkedHashMap<>();
        Map<String, Object> snapshot = new LinkedHashMap<>();

        snapshot.put("incidentId", incident.getId());
        snapshot.put("title", incident.getTitle());
        snapshot.put("description", incident.getDescription());
        snapshot.put("affectedService", incident.getAffectedService());
        snapshot.put("detectedAt", incident.getDetectedAt());
        snapshot.put("awareAt", incident.getAwareAt());
        snapshot.put("outageMinutes", incident.getOutageMinutes());
        snapshot.put("affectedUsers", incident.getAffectedUsers());

        content.put("incidentSnapshot", snapshot);
        content.put("documentFields", fields);

        return content;
    }

    private ObligationDocument getDocument(UUID documentId) {

        return documentRepository.findById(documentId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Documento non trovato"
            ));
    }
}
