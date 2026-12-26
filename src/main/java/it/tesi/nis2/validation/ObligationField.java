package it.tesi.nis2.validation;

import static it.tesi.nis2.validation.Requirement.NOT_APPLICABLE;
import static it.tesi.nis2.validation.Requirement.OPTIONAL;
import static it.tesi.nis2.validation.Requirement.REQUIRED;

import java.util.List;
import java.util.Optional;

import it.tesi.nis2.entity.ObligationType;

/**
 * Catalogo dei campi dei tre adempimenti di notifica (D.Lgs. 138/2024, art. 25).
 *
 * <p>È l'unica fonte di verità per:
 * <ul>
 *   <li>la validazione differenziata per adempimento ({@link ObligationDocumentValidator});</li>
 *   <li>la matrice campo/adempimento ({@link RequiredFieldMatrix}), generata da questo enum
 *       e quindi sempre coerente con il comportamento del codice;</li>
 *   <li>il riuso dei dati fra pre-notifica, notifica e relazione finale.</li>
 * </ul>
 *
 * <p>L'ordine dei tre livelli di obbligatorietà è: pre-notifica (24h), notifica (72h),
 * relazione finale (1 mese).
 */
public enum ObligationField {

    // --- Dati ricavati dalla scheda incidente --------------------------------
    INCIDENT_TITLE("incidentTitle", "Titolo dell'incidente",
        FieldSource.INCIDENT, FieldType.TEXT, REQUIRED, REQUIRED, REQUIRED),

    AFFECTED_SERVICE("affectedService", "Servizio critico coinvolto",
        FieldSource.INCIDENT, FieldType.TEXT, REQUIRED, REQUIRED, REQUIRED),

    DETECTED_AT("detectedAt", "Data e ora di rilevamento",
        FieldSource.INCIDENT, FieldType.DATETIME, REQUIRED, REQUIRED, REQUIRED),

    AWARE_AT("awareAt", "Data e ora di presa di conoscenza",
        FieldSource.INCIDENT, FieldType.DATETIME, REQUIRED, REQUIRED, REQUIRED),

    AFFECTED_USERS("affectedUsers", "Utenti impattati",
        FieldSource.INCIDENT, FieldType.INTEGER, OPTIONAL, REQUIRED, REQUIRED),

    OUTAGE_MINUTES("outageMinutes", "Durata dell'interruzione (minuti)",
        FieldSource.INCIDENT, FieldType.INTEGER, OPTIONAL, REQUIRED, REQUIRED),

    // --- Dati ricavati dalla classificazione ---------------------------------
    TAXONOMY_ID("taxonomyId", "Tassonomia di riferimento",
        FieldSource.CLASSIFICATION, FieldType.TEXT, OPTIONAL, REQUIRED, REQUIRED),

    TAXONOMY_ENTRY_CODE("taxonomyEntryCode", "Codice categoria della tassonomia",
        FieldSource.CLASSIFICATION, FieldType.TEXT, OPTIONAL, REQUIRED, REQUIRED),

    TAXONOMY_ENTRY_DESCRIPTION("taxonomyEntryDescription", "Descrizione della categoria",
        FieldSource.CLASSIFICATION, FieldType.TEXT, OPTIONAL, REQUIRED, REQUIRED),

    // Caratterizzazione facoltativa con la Tassonomia Cyber ACN (MISP machinetag)
    CYBER_TAGS("cyberTags", "Caratterizzazione Tassonomia Cyber ACN",
        FieldSource.CLASSIFICATION, FieldType.TEXT, NOT_APPLICABLE, OPTIONAL, OPTIONAL),

    // --- Dati inseriti dall'operatore ----------------------------------------
    CONTACT_NAME("contactName", "Referente della notifica",
        FieldSource.OPERATOR, FieldType.TEXT, REQUIRED, REQUIRED, REQUIRED),

    CONTACT_EMAIL("contactEmail", "E-mail del referente",
        FieldSource.OPERATOR, FieldType.EMAIL, REQUIRED, REQUIRED, REQUIRED),

    CONTACT_PHONE("contactPhone", "Telefono del referente",
        FieldSource.OPERATOR, FieldType.TEXT, OPTIONAL, OPTIONAL, OPTIONAL),

    SUMMARY("summary", "Descrizione sintetica dell'evento",
        FieldSource.OPERATOR, FieldType.TEXT, REQUIRED, REQUIRED, REQUIRED),

    SUSPECTED_MALICIOUS("suspectedMalicious",
        "Sospetto atto illegittimo o malevolo",
        FieldSource.OPERATOR, FieldType.BOOLEAN, REQUIRED, REQUIRED, REQUIRED),

    CROSS_BORDER_IMPACT("crossBorderImpact", "Possibile impatto transfrontaliero",
        FieldSource.OPERATOR, FieldType.BOOLEAN, REQUIRED, REQUIRED, REQUIRED),

    SEVERITY("severity", "Valutazione di gravità",
        FieldSource.OPERATOR, FieldType.CHOICE, OPTIONAL, REQUIRED, REQUIRED,
        List.of("BASSA", "MEDIA", "ALTA", "CRITICA")),

    IMPACT_ASSESSMENT("impactAssessment", "Valutazione dell'impatto",
        FieldSource.OPERATOR, FieldType.TEXT, NOT_APPLICABLE, REQUIRED, REQUIRED),

    INDICATORS_OF_COMPROMISE("indicatorsOfCompromise",
        "Indicatori di compromissione (IoC)",
        FieldSource.OPERATOR, FieldType.TEXT, NOT_APPLICABLE, OPTIONAL, OPTIONAL),

    MITIGATION_MEASURES("mitigationMeasures",
        "Misure di attenuazione adottate e in corso",
        FieldSource.OPERATOR, FieldType.TEXT, NOT_APPLICABLE, OPTIONAL, REQUIRED),

    DETAILED_DESCRIPTION("detailedDescription", "Descrizione dettagliata dell'incidente",
        FieldSource.OPERATOR, FieldType.TEXT, NOT_APPLICABLE, NOT_APPLICABLE, REQUIRED),

    ROOT_CAUSE("rootCause", "Tipo di minaccia o causa di fondo",
        FieldSource.OPERATOR, FieldType.TEXT, NOT_APPLICABLE, NOT_APPLICABLE, REQUIRED),

    CROSS_BORDER_DETAILS("crossBorderDetails", "Dettagli dell'impatto transfrontaliero",
        FieldSource.OPERATOR, FieldType.TEXT, NOT_APPLICABLE, NOT_APPLICABLE, OPTIONAL);

    private final String key;
    private final String label;
    private final FieldSource source;
    private final FieldType type;
    private final Requirement preNotification;
    private final Requirement notification72h;
    private final Requirement finalReport;
    private final List<String> allowedValues;

    ObligationField(String key, String label, FieldSource source, FieldType type,
            Requirement preNotification, Requirement notification72h,
            Requirement finalReport) {
        this(key, label, source, type, preNotification, notification72h,
            finalReport, List.of());
    }

    ObligationField(String key, String label, FieldSource source, FieldType type,
            Requirement preNotification, Requirement notification72h,
            Requirement finalReport, List<String> allowedValues) {
        this.key = key;
        this.label = label;
        this.source = source;
        this.type = type;
        this.preNotification = preNotification;
        this.notification72h = notification72h;
        this.finalReport = finalReport;
        this.allowedValues = allowedValues;
    }

    /**
     * Obbligatorietà del campo per l'adempimento indicato (O, F oppure non previsto).
     */
    public Requirement requirementFor(ObligationType obligationType) {
        return switch (obligationType) {
            case PRE_NOTIFICATION -> preNotification;
            case NOTIFICATION_72H -> notification72h;
            case FINAL_REPORT -> finalReport;
        };
    }

    /**
     * Vero se il campo fa parte dell'adempimento (obbligatorio o facoltativo).
     */
    public boolean isApplicableTo(ObligationType obligationType) {
        return requirementFor(obligationType) != NOT_APPLICABLE;
    }

    /**
     * Campi previsti per l'adempimento, nell'ordine del catalogo (lo stesso del modulo e del PDF).
     */
    public static List<ObligationField> applicableTo(ObligationType obligationType) {
        return List.of(values()).stream()
            .filter(field -> field.isApplicableTo(obligationType))
            .toList();
    }

    /**
     * Cerca un campo per chiave; vuoto se la chiave non esiste nel catalogo.
     */
    public static Optional<ObligationField> byKey(String key) {
        return List.of(values()).stream()
            .filter(field -> field.key.equals(key))
            .findFirst();
    }

    public String getKey() { return key; }
    public String getLabel() { return label; }
    public FieldSource getSource() { return source; }
    public FieldType getType() { return type; }
    public List<String> getAllowedValues() { return allowedValues; }
}
