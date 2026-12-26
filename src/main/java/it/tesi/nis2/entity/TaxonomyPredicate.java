
package it.tesi.nis2.entity;

import java.util.UUID;

import jakarta.persistence.*;

/**
 * Predicato della Tassonomia Cyber ACN: una dimensione con cui descrivere l'incidente
 * (es. impatto, causa, vettore). Ogni predicato ha più valori ({@link TaxonomyEntry}).
 */
@Entity
@Table(name = "taxonomy_predicates",
    uniqueConstraints = @UniqueConstraint(
        columnNames = {"taxonomy_version_id", "value"}))
public class TaxonomyPredicate {

    @Id
    @GeneratedValue
    private UUID id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "taxonomy_version_id")
    private TaxonomyVersion taxonomyVersion;

    /**
     * Nome tecnico del predicato (usato nel machinetag) e nome esteso leggibile.
     */
    @Column(nullable = false)
    private String value;

    @Column(nullable = false)
    private String expanded;

    /**
     * Identificativo del predicato nel file MISP di origine.
     */
    @Column(name = "external_uuid", nullable = false, unique = true)
    private String externalUuid;

    public TaxonomyPredicate() {
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public TaxonomyVersion getTaxonomyVersion() { return taxonomyVersion; }
    public void setTaxonomyVersion(TaxonomyVersion taxonomyVersion) {
        this.taxonomyVersion = taxonomyVersion;
    }

    public String getValue() { return value; }
    public void setValue(String value) { this.value = value; }

    public String getExpanded() { return expanded; }
    public void setExpanded(String expanded) { this.expanded = expanded; }

    public String getExternalUuid() { return externalUuid; }
    public void setExternalUuid(String externalUuid) {
        this.externalUuid = externalUuid;
    }
}
