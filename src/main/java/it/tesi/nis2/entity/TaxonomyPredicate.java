
package it.tesi.nis2.entity;

import java.util.UUID;

import jakarta.persistence.*;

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

    @Column(nullable = false)
    private String value;

    @Column(nullable = false)
    private String expanded;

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
