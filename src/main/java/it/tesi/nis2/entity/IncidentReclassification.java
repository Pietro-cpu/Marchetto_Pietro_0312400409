
package it.tesi.nis2.entity;

import java.time.OffsetDateTime;
import java.util.UUID;

import jakarta.persistence.*;

/**
 * Evento di riclassificazione dell'incidente (tabella {@code incident_reclassifications}).
 * <p>
 * È il cuore della gestione della riclassificazione tardiva: invece di modificare i documenti
 * già trasmessi, si registra un evento con classificazione precedente, nuova, momento e
 * motivazione. Le colonne sono {@code updatable = false}: una volta registrato, l'evento non
 * cambia. La relazione finale espone l'elenco di questi eventi.
 */
@Entity
@Table(name = "incident_reclassifications")
public class IncidentReclassification {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne
    @JoinColumn(name = "incident_id", nullable = false)
    private Incident incident;

    /**
     * Classificazione prima del cambiamento (tassonomia, codice e testo).
     */
    @Column(nullable = false, updatable = false)
    private String previousTaxonomyId;

    @Column(nullable = false, updatable = false)
    private String previousEntryCode;

    @Column(updatable = false, columnDefinition = "TEXT")
    private String previousDescription;

    /**
     * Classificazione dopo il cambiamento (tassonomia, codice e testo).
     */
    @Column(nullable = false, updatable = false)
    private String newTaxonomyId;

    @Column(nullable = false, updatable = false)
    private String newEntryCode;

    @Column(updatable = false, columnDefinition = "TEXT")
    private String newDescription;

    /**
     * Motivazione del cambiamento, obbligatoria.
     */
    @Column(nullable = false, updatable = false, columnDefinition = "TEXT")
    private String reason;

    /**
     * Momento della riclassificazione.
     */
    @Column(nullable = false, updatable = false)
    private OffsetDateTime reclassifiedAt;

    /**
     * Versione della notifica 72h già trasmessa al momento della riclassificazione: dimostra quale
     * documento era stato inviato con la classificazione precedente.
     */
    @Column(updatable = false)
    private UUID notificationVersionId;

    /**
     * true se la riclassificazione è avvenuta dopo la trasmissione della notifica 72h.
     */
    @Column(nullable = false, updatable = false)
    private boolean afterNotificationTransmitted;

    /**
     * Versione della relazione finale che riporta questo evento, valorizzata alla finalizzazione.
     */
    private UUID finalReportVersionId;

    public UUID getId() {
        return id;
    }

    public Incident getIncident() {
        return incident;
    }

    public void setIncident(Incident incident) {
        this.incident = incident;
    }

    public String getPreviousTaxonomyId() {
        return previousTaxonomyId;
    }

    public void setPreviousTaxonomyId(String value) {
        this.previousTaxonomyId = value;
    }

    public String getPreviousEntryCode() {
        return previousEntryCode;
    }

    public void setPreviousEntryCode(String value) {
        this.previousEntryCode = value;
    }

    public String getPreviousDescription() {
        return previousDescription;
    }

    public void setPreviousDescription(String value) {
        this.previousDescription = value;
    }

    public String getNewTaxonomyId() {
        return newTaxonomyId;
    }

    public void setNewTaxonomyId(String value) {
        this.newTaxonomyId = value;
    }

    public String getNewEntryCode() {
        return newEntryCode;
    }

    public void setNewEntryCode(String value) {
        this.newEntryCode = value;
    }

    public String getNewDescription() {
        return newDescription;
    }

    public void setNewDescription(String value) {
        this.newDescription = value;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public OffsetDateTime getReclassifiedAt() {
        return reclassifiedAt;
    }

    public void setReclassifiedAt(OffsetDateTime value) {
        this.reclassifiedAt = value;
    }

    public UUID getNotificationVersionId() {
        return notificationVersionId;
    }

    public void setNotificationVersionId(UUID value) {
        this.notificationVersionId = value;
    }

    public boolean isAfterNotificationTransmitted() {
        return afterNotificationTransmitted;
    }

    public void setAfterNotificationTransmitted(boolean value) {
        this.afterNotificationTransmitted = value;
    }

    public UUID getFinalReportVersionId() {
        return finalReportVersionId;
    }

    public void setFinalReportVersionId(UUID value) {
        this.finalReportVersionId = value;
    }
}
