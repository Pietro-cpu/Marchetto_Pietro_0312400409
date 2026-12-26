package it.tesi.nis2.entity;

import java.time.OffsetDateTime;
import java.util.UUID;

import org.hibernate.annotations.Immutable;

import jakarta.persistence.*;

/**
 * Modifica di un campo della scheda incidente (tabella {@code incident_changes}).
 * <p>
 * Lo storico è append-only: una riga non viene mai aggiornata né cancellata.
 * {@link Immutable} impedisce a Hibernate di generare UPDATE, le colonne sono
 * {@code updatable = false} e su PostgreSQL un trigger (migrazione V8) rifiuta UPDATE e
 * DELETE anche se eseguiti direttamente in SQL.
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

    /**
     * Nome del campo modificato (es. {@code affectedUsers}).
     */
    @Column(name = "field_name", nullable = false, updatable = false, length = 60)
    private String fieldName;

    /**
     * Valore prima e dopo la modifica, in forma testuale.
     */
    @Column(name = "old_value", updatable = false, length = 3000)
    private String oldValue;

    @Column(name = "new_value", updatable = false, length = 3000)
    private String newValue;

    /**
     * Motivazione della modifica: obbligatoria dopo la trasmissione di un documento.
     */
    @Column(updatable = false, length = 2000)
    private String reason;

    /**
     * true se la modifica è avvenuta dopo la trasmissione di almeno un documento.
     */
    @Column(name = "after_transmission", nullable = false, updatable = false)
    private boolean afterTransmission;

    /**
     * Costruttore vuoto richiesto da JPA.
     */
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

    /**
     * Ulteriore protezione: Hibernate non può cancellare una riga dello storico.
     */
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
