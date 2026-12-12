
package it.tesi.nis2.entity;

import java.time.OffsetDateTime;
import java.util.UUID;

import jakarta.persistence.*;

@Entity
@Table(name = "incident_reclassifications")
public class IncidentReclassification {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne
    @JoinColumn(name = "incident_id", nullable = false)
    private Incident incident;

    @Column(nullable = false)
    private String previousTaxonomyId;

    @Column(nullable = false)
    private String previousEntryCode;

    @Column(columnDefinition = "TEXT")
    private String previousDescription;

    @Column(nullable = false)
    private String newTaxonomyId;

    @Column(nullable = false)
    private String newEntryCode;

    @Column(columnDefinition = "TEXT")
    private String newDescription;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String reason;

    @Column(nullable = false)
    private OffsetDateTime reclassifiedAt;

    // Riferimento alla versione della notifica 72h già trasmessa
    private UUID notificationVersionId;

    // Sarà valorizzato quando verrà creata la versione del rapporto finale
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

    public UUID getFinalReportVersionId() {
        return finalReportVersionId;
    }

    public void setFinalReportVersionId(UUID value) {
        this.finalReportVersionId = value;
    }
}
