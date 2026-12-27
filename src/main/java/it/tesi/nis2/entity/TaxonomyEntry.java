
package it.tesi.nis2.entity;

import java.util.UUID;

import jakarta.persistence.*;

/**
 * Valore di un predicato della Tassonomia Cyber ACN; è l'attributo che si associa all'incidente.
 */
@Entity
@Table(name = "taxonomy_entries",
    uniqueConstraints = @UniqueConstraint(
        columnNames = {"predicate_id", "value"}))
public class TaxonomyEntry {

    @Id
    @GeneratedValue
    private UUID id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "predicate_id")
    private TaxonomyPredicate predicate;

    /**
     * Valore tecnico (usato nel machinetag) e forma estesa leggibile.
     */
    @Column(nullable = false)
    private String value;

    @Column(nullable = false)
    private String expanded;

    /**
     * Descrizione del valore riportata dal file sorgente.
     */
    @Column(columnDefinition = "TEXT")
    private String description;

    private String colour;

    /**
     * Identificativo del valore nel file MISP di origine.
     */
    @Column(name = "external_uuid", nullable = false, unique = true)
    private String externalUuid;

    public TaxonomyEntry() {
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public TaxonomyPredicate getPredicate() { return predicate; }
    public void setPredicate(TaxonomyPredicate predicate) {
        this.predicate = predicate;
    }

    public String getValue() { return value; }
    public void setValue(String value) { this.value = value; }

    public String getExpanded() { return expanded; }
    public void setExpanded(String expanded) { this.expanded = expanded; }

    public String getDescription() { return description; }
    public void setDescription(String description) {
        this.description = description;
    }

    public String getColour() { return colour; }
    public void setColour(String colour) { this.colour = colour; }

    public String getExternalUuid() { return externalUuid; }
    public void setExternalUuid(String externalUuid) {
        this.externalUuid = externalUuid;
    }
}
