package it.tesi.nis2.service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Component;

import it.tesi.nis2.entity.Incident;
import it.tesi.nis2.entity.IncidentReclassification;
import it.tesi.nis2.entity.ObligationDocument;
import it.tesi.nis2.entity.ObligationType;
import it.tesi.nis2.repository.IncidentClassificationRepository;
import it.tesi.nis2.repository.IncidentReclassificationRepository;
import it.tesi.nis2.validation.FieldSource;
import it.tesi.nis2.validation.ObligationField;

/**
 * Compone il contenuto di un documento di adempimento.
 *
 * <p>I campi con origine {@link FieldSource#INCIDENT} e
 * {@link FieldSource#CLASSIFICATION} non vengono digitati dall'operatore ma
 * riusati dalla scheda incidente e dalla classificazione corrente: in questo
 * modo i tre adempimenti restano coerenti fra loro. Il contenuto viene
 * serializzato in JSON con chiavi ordinate secondo il catalogo, così l'hash
 * SHA-256 è riproducibile.
 */
@Component
public class DocumentContentAssembler {

    /**
     * Identificativo del formato del contenuto, salvato in ogni versione: se il formato cambiasse,
     * le versioni già salvate resterebbero riconoscibili.
     */
    public static final String SCHEMA = "nis2-obligation-document/1";

    private final IncidentClassificationRepository classificationRepository;
    private final IncidentReclassificationRepository reclassificationRepository;
    private final IncidentCyberTagService cyberTagService;

    public DocumentContentAssembler(
            IncidentClassificationRepository classificationRepository,
            IncidentReclassificationRepository reclassificationRepository,
            IncidentCyberTagService cyberTagService) {
        this.cyberTagService = cyberTagService;
        this.classificationRepository = classificationRepository;
        this.reclassificationRepository = reclassificationRepository;
    }

    /**
     * Restituisce i valori di tutti i campi previsti per l'adempimento,
     * combinando dati operatore, scheda incidente e classificazione.
     */
    public Map<String, Object> resolveFields(
            ObligationDocument document,
            Map<String, Object> operatorFields) {

        ObligationType type = document.getObligationType();
        Map<String, Object> incidentValues = incidentValues(document.getIncident());
        Map<String, Object> classificationValues =
            classificationValues(document.getIncident());

        Map<String, Object> resolved = new LinkedHashMap<>();

        for (ObligationField field : ObligationField.applicableTo(type)) {

            // Ogni campo prende il valore dalla propria origine dichiarata nel catalogo
            Object value = switch (field.getSource()) {
                case INCIDENT -> incidentValues.get(field.getKey());
                case CLASSIFICATION -> classificationValues.get(field.getKey());
                case OPERATOR -> normalize(operatorFields.get(field.getKey()));
            };

            resolved.put(field.getKey(), value);
        }

        return resolved;
    }

    /**
     * Struttura completa del documento salvata in ogni versione: tipo, identificativi, scadenza,
     * campi e, per la relazione finale, lo storico delle classificazioni.
     */
    public Map<String, Object> buildContent(
            ObligationDocument document,
            Map<String, Object> resolvedFields) {

        Map<String, Object> content = new LinkedHashMap<>();

        content.put("schema", SCHEMA);
        content.put("obligationType", document.getObligationType().name());
        content.put("documentId", document.getId().toString());
        content.put("incidentId", document.getIncident().getId().toString());
        content.put("dueAt", document.getDueAt() == null
            ? null : document.getDueAt().toString());
        content.put("fields", resolvedFields);

        // La relazione finale espone lo storico delle riclassificazioni:
        // classificazione precedente, nuova, momento e motivazione.
        if (document.getObligationType() == ObligationType.FINAL_REPORT) {
            content.put("classificationHistory",
                classificationHistory(document.getIncident()));
        }

        return content;
    }

    /**
     * Estrae i soli campi compilati dall'operatore da una mappa di campi risolti
     * (i dati dell'incidente e della classificazione sono sempre ricalcolati).
     */
    public static Map<String, Object> operatorFieldsOf(Map<String, Object> fields) {

        Map<String, Object> result = new LinkedHashMap<>();

        fields.forEach((key, value) -> ObligationField.byKey(key)
            .filter(f -> f.getSource() == FieldSource.OPERATOR)
            .ifPresent(f -> result.put(key, value)));

        return result;
    }

    /**
     * Storico delle riclassificazioni da riportare nella relazione finale: per ogni evento
     * classificazione precedente, nuova, momento, motivazione e versione della notifica già trasmessa.
     */
    private List<Map<String, Object>> classificationHistory(Incident incident) {

        List<Map<String, Object>> history = new ArrayList<>();

        for (IncidentReclassification r : reclassificationRepository
                .findByIncident_IdOrderByReclassifiedAtAsc(incident.getId())) {

            Map<String, Object> item = new LinkedHashMap<>();
            item.put("reclassificationId", r.getId().toString());
            item.put("previousTaxonomyId", r.getPreviousTaxonomyId());
            item.put("previousEntryCode", r.getPreviousEntryCode());
            item.put("previousDescription", r.getPreviousDescription());
            item.put("newTaxonomyId", r.getNewTaxonomyId());
            item.put("newEntryCode", r.getNewEntryCode());
            item.put("newDescription", r.getNewDescription());
            item.put("reclassifiedAt", r.getReclassifiedAt().toString());
            item.put("reason", r.getReason());
            item.put("afterNotificationTransmitted", r.isAfterNotificationTransmitted());
            item.put("notificationVersionId", r.getNotificationVersionId() == null
                ? null : r.getNotificationVersionId().toString());
            history.add(item);
        }

        return history;
    }

    /**
     * Valori dei campi che provengono dalla scheda incidente.
     */
    private static Map<String, Object> incidentValues(Incident incident) {

        Map<String, Object> values = new LinkedHashMap<>();
        values.put(ObligationField.INCIDENT_TITLE.getKey(), incident.getTitle());
        values.put(ObligationField.AFFECTED_SERVICE.getKey(),
            incident.getAffectedService() == null ? null : incident.getAffectedService().name());
        values.put(ObligationField.DETECTED_AT.getKey(),
            incident.getDetectedAt() == null ? null : incident.getDetectedAt().toString());
        values.put(ObligationField.AWARE_AT.getKey(),
            incident.getAwareAt() == null ? null : incident.getAwareAt().toString());
        values.put(ObligationField.AFFECTED_USERS.getKey(), incident.getAffectedUsers());
        values.put(ObligationField.OUTAGE_MINUTES.getKey(), incident.getOutageMinutes());
        return values;
    }

    /**
     * Valori dei campi che provengono dalla classificazione corrente e dagli attributi TC-ACN.
     */
    private Map<String, Object> classificationValues(Incident incident) {

        Map<String, Object> values = new LinkedHashMap<>();

        classificationRepository.findByIncident_Id(incident.getId()).ifPresent(c -> {
            values.put(ObligationField.TAXONOMY_ID.getKey(), c.getTaxonomyId());
            values.put(ObligationField.TAXONOMY_ENTRY_CODE.getKey(), c.getEntryCode());
            values.put(ObligationField.TAXONOMY_ENTRY_DESCRIPTION.getKey(),
                c.getDescriptionSnapshot());
        });

        values.put(ObligationField.CYBER_TAGS.getKey(), cyberTagService.machineTags(incident.getId()));

        return values;
    }

    /**
     * Toglie gli spazi iniziali e finali; un testo vuoto è trattato come campo non compilato.
     */
    private static Object normalize(Object value) {
        if (value instanceof String s) {
            String trimmed = s.trim();
            return trimmed.isEmpty() ? null : trimmed;
        }
        return value;
    }
}
