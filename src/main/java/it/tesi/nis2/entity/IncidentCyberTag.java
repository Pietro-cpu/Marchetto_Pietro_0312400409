package it.tesi.nis2.entity;

import java.time.OffsetDateTime;
import java.util.UUID;

import jakarta.persistence.*;

/**
 * Attributo facoltativo della Tassonomia Cyber ACN associato a un incidente (tabella
 * {@code incident_cyber_tags}).
 * <p>
 * A differenza della classificazione, che è una sola voce, un incidente può avere più
 * attributi (es. tipo di impatto, vettore, causa). Ogni coppia incidente-attributo è unica.
 */
@Entity
@Table(name = "incident_cyber_tags")
public class IncidentCyberTag {

    @Id
    private UUID id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "incident_id", nullable = false, updatable = false)
    private Incident incident;

    @ManyToOne(optional = false)
    @JoinColumn(name = "taxonomy_entry_id", nullable = false, updatable = false)
    private TaxonomyEntry entry;

    @Column(name = "tagged_at", nullable = false, updatable = false)
    private OffsetDateTime taggedAt;

    /**
     * Costruttore vuoto richiesto da JPA.
     */
    protected IncidentCyberTag() {
    }

    public IncidentCyberTag(Incident incident, TaxonomyEntry entry, OffsetDateTime taggedAt) {
        this.id = UUID.randomUUID();
        this.incident = incident;
        this.entry = entry;
        this.taggedAt = taggedAt;
    }

    /** Forma MISP machinetag: namespace:predicato="valore". */
    public String machineTag() {
        TaxonomyPredicate predicate = entry.getPredicate();
        return predicate.getTaxonomyVersion().getNamespace() + ":" + predicate.getValue()
            + "=\"" + entry.getValue() + "\"";
    }

    public UUID getId() { return id; }
    public Incident getIncident() { return incident; }
    public TaxonomyEntry getEntry() { return entry; }
    public OffsetDateTime getTaggedAt() { return taggedAt; }
}
