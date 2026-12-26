package it.tesi.nis2.service;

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

import it.tesi.nis2.dto.IncidentAuditResponse;
import it.tesi.nis2.dto.IncidentAuditResponse.DocumentTrail;
import it.tesi.nis2.dto.IncidentAuditResponse.VersionTrail;
import it.tesi.nis2.dto.IncidentClassificationResponse;
import it.tesi.nis2.dto.IncidentReclassificationResponse;
import it.tesi.nis2.entity.Incident;
import it.tesi.nis2.entity.ObligationDocumentVersion;
import it.tesi.nis2.repository.IncidentClassificationRepository;
import it.tesi.nis2.repository.IncidentReclassificationRepository;
import it.tesi.nis2.repository.IncidentRepository;
import it.tesi.nis2.repository.ObligationDocumentRepository;
import it.tesi.nis2.repository.ObligationDocumentVersionRepository;
import it.tesi.nis2.validation.ObligationField;

/**
 * Traccia di audit di un incidente: stato, classificazione corrente, documenti con tutte le
 * versioni (hash ed esito della verifica di integrità) ed eventi di riclassificazione.
 * <p>
 * Serve a dimostrare, prima e dopo una riclassificazione tardiva, che i documenti già trasmessi
 * sono rimasti identici (stesso identificativo di versione, stesso hash, stessa classificazione).
 */
@Service
public class IncidentAuditService {

    private static final TypeReference<LinkedHashMap<String, Object>> MAP_TYPE =
        new TypeReference<>() {};

    private final IncidentRepository incidentRepository;
    private final IncidentClassificationRepository classificationRepository;
    private final IncidentReclassificationRepository reclassificationRepository;
    private final ObligationDocumentRepository documentRepository;
    private final ObligationDocumentVersionRepository versionRepository;
    private final ObjectMapper objectMapper;

    public IncidentAuditService(
            IncidentRepository incidentRepository,
            IncidentClassificationRepository classificationRepository,
            IncidentReclassificationRepository reclassificationRepository,
            ObligationDocumentRepository documentRepository,
            ObligationDocumentVersionRepository versionRepository,
            ObjectMapper objectMapper) {
        this.incidentRepository = incidentRepository;
        this.classificationRepository = classificationRepository;
        this.reclassificationRepository = reclassificationRepository;
        this.documentRepository = documentRepository;
        this.versionRepository = versionRepository;
        this.objectMapper = objectMapper;
    }

    /**
     * Fotografia completa dello stato dell'incidente, in sola lettura.
     */
    @Transactional(readOnly = true)
    public IncidentAuditResponse trail(UUID incidentId) {

        Incident incident = incidentRepository.findById(incidentId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Incidente non trovato"));

        List<DocumentTrail> documents = documentRepository.findByIncident_Id(incidentId)
            .stream()
            .sorted((a, b) -> a.getObligationType().compareTo(b.getObligationType()))
            .map(d -> new DocumentTrail(
                d.getId(),
                d.getObligationType(),
                d.getStatus(),
                d.getFinalizedVersionId(),
                d.getTransmittedVersionId(),
                d.getTransmittedAt(),
                versionRepository.findByDocument_IdOrderByVersionNumber(d.getId())
                    .stream().map(this::versionTrail).toList()))
            .toList();

        return new IncidentAuditResponse(
            incident.getId(),
            incident.getStatus(),
            incident.getSignificant(),
            classificationRepository.findByIncident_Id(incidentId)
                .map(IncidentClassificationResponse::fromEntity).orElse(null),
            documents,
            reclassificationRepository.findByIncident_IdOrderByReclassifiedAtAsc(incidentId)
                .stream().map(IncidentReclassificationResponse::fromEntity).toList());
    }

    /**
     * Riepilogo di una versione: numero, hash, esito della verifica di integrità e codice di
     * classificazione contenuto nel documento (per mostrare che non cambia dopo la riclassificazione).
     */
    private VersionTrail versionTrail(ObligationDocumentVersion v) {

        Map<String, Object> content = objectMapper.readValue(v.getContent(), MAP_TYPE);
        Object entryCode = content.get("fields") instanceof Map<?, ?> fields
            ? fields.get(ObligationField.TAXONOMY_ENTRY_CODE.getKey())
            : null;

        return new VersionTrail(
            v.getId(),
            v.getVersionNumber(),
            v.isFinalized(),
            v.getContentSha256(),
            DocumentExportService.verifyIntegrity(v),
            entryCode == null ? null : entryCode.toString(),
            v.getCreatedAt());
    }
}
