package it.tesi.nis2.entity;

import java.time.OffsetDateTime;
import java.util.UUID;
import jakarta.persistence.*;

/**
 * Documento di adempimento (tabella {@code obligation_documents}): uno per tipo di adempimento
 * e per incidente, garantito dal vincolo di unicità.
 * <p>
 * Il documento non contiene il testo: il contenuto è nelle sue versioni
 * ({@link ObligationDocumentVersion}). Qui si registrano stato, scadenza, numero dell'ultima
 * versione e quali versioni sono state finalizzate e trasmesse.
 */
@Entity
@Table(
    name = "obligation_documents",
    uniqueConstraints = @UniqueConstraint(
        name = "uk_incident_obligation_type",
        columnNames = {"incident_id", "obligation_type"}
    )
)
public class ObligationDocument {

    @Id
    @GeneratedValue
    private UUID id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "incident_id", nullable = false)
    private Incident incident;

    /**
     * Tipo di adempimento: pre-notifica, notifica o relazione finale.
     */
    @Enumerated(EnumType.STRING)
    @Column(name = "obligation_type", nullable = false)
    private ObligationType obligationType;

    /**
     * Stato del documento: DRAFT, FINALIZED, TRANSMITTED.
     */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ObligationDocumentStatus status;

    /**
     * Scadenza dell'adempimento, calcolata dal sistema (24h e 72h dalla presa di conoscenza,
     * un mese dalla trasmissione della notifica).
     */
    private OffsetDateTime dueAt;
    /**
     * Momento della trasmissione registrata.
     */
    private OffsetDateTime transmittedAt;

    /**
     * Numero dell'ultima versione salvata (0 = nessuna versione).
     */
    @Column(nullable = false)
    private int latestVersionNumber = 0;

    /**
     * Versione congelata al momento della finalizzazione.
     */
    private UUID finalizedVersionId;

    /**
     * Versione effettivamente trasmessa al CSIRT Italia (immutabile).
     */
    private UUID transmittedVersionId;

    /**
     * true se la trasmissione è avvenuta oltre il termine previsto.
     */
    private Boolean transmittedLate;

    /**
     * Valori iniziali impostati prima del primo salvataggio.
     */
    @PrePersist
    void prePersist() {
        if (id == null) id = UUID.randomUUID();
        if (status == null) status = ObligationDocumentStatus.DRAFT;
    }
    public OffsetDateTime getDueAt() {
        return dueAt;
    }

    public void setDueAt(OffsetDateTime dueAt) {
        this.dueAt = dueAt;
    }

    public OffsetDateTime getTransmittedAt() {
        return transmittedAt;
    }

    public void setTransmittedAt(OffsetDateTime transmittedAt) {
        this.transmittedAt = transmittedAt;
    }
    public UUID getFinalizedVersionId() { return finalizedVersionId; }
    public void setFinalizedVersionId(UUID value) { this.finalizedVersionId = value; }
    public UUID getTransmittedVersionId() { return transmittedVersionId; }
    public void setTransmittedVersionId(UUID value) { this.transmittedVersionId = value; }
    public Boolean getTransmittedLate() { return transmittedLate; }
    public void setTransmittedLate(Boolean value) { this.transmittedLate = value; }

    public UUID getId() { return id; }
    public Incident getIncident() { return incident; }
    public void setIncident(Incident incident) { this.incident = incident; }
    public ObligationType getObligationType() { return obligationType; }
    public void setObligationType(ObligationType type) { this.obligationType = type; }
    public ObligationDocumentStatus getStatus() { return status; }
    public void setStatus(ObligationDocumentStatus status) { this.status = status; }
    public int getLatestVersionNumber() { return latestVersionNumber; }
    public void setLatestVersionNumber(int number) { this.latestVersionNumber = number; }
}