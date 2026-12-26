package it.tesi.nis2.entity;

import java.time.OffsetDateTime;
import java.util.UUID;

import org.hibernate.annotations.Immutable;

import jakarta.persistence.*;

/**
 * Modifica di un campo della scheda incidente. Lo storico è append-only:
 * una riga non viene mai aggiornata né cancellata.
 */
@Entity
@Immutable
@Table(name = "incident_changes")
public class IncidentChange {

    @Id
    private UUID id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "incident_id", nullable = false, updatable = false)
    private Incident incident;

    @Column(name = "changed_at", nullable = false, updatable = false)
    private OffsetDateTime changedAt;

    @Column(name = "field_name", nullable = false, updatable = false, length = 60)
    private String fieldName;

    @Column(name = "old_value", updatable = false, length = 3000)
    private String oldValue;

    @Column(name = "new_value", updatable = false, length = 3000)
    private String newValue;

    @Column(updatable = false, length = 2000)
    private String reason;

    @Column(name = "after_transmission", nullable = false, updatable = false)
    private boolean afterTransmission;

    protected IncidentChange() {
    }

    public IncidentChange(Incident incident, OffsetDateTime changedAt, String fieldName,
            String oldValue, String newValue, String reason, boolean afterTransmission) {
        this.id = UUID.randomUUID();
        this.incident = incident;
        this.changedAt = changedAt;
        this.fieldName = fieldName;
        this.oldValue = oldValue;
        this.newValue = newValue;
        this.reason = reason;
        this.afterTransmission = afterTransmission;
    }

    @PreRemove
    void preventRemoval() {
        throw new IllegalStateException("Lo storico delle modifiche è append-only");
    }

    public UUID getId() { return id; }
    public Incident getIncident() { return incident; }
    public OffsetDateTime getChangedAt() { return changedAt; }
    public String getFieldName() { return fieldName; }
    public String getOldValue() { return oldValue; }
    public String getNewValue() { return newValue; }
    public String getReason() { return reason; }
    public boolean isAfterTransmission() { return afterTransmission; }
}
