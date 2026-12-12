package it.tesi.nis2.entity;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.UUID;
import java.time.OffsetDateTime;
import jakarta.persistence.*;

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

    @Enumerated(EnumType.STRING)
    @Column(name = "obligation_type", nullable = false)
    private ObligationType obligationType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ObligationDocumentStatus status;

    private OffsetDateTime dueAt;
    private OffsetDateTime transmittedAt;

    @Column(nullable = false)
    private int latestVersionNumber = 0;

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