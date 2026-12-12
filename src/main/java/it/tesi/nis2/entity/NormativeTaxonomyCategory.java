
package it.tesi.nis2.entity;

import java.util.UUID;

import jakarta.persistence.*;

@Entity
@Table(name = "normative_taxonomy_categories")
public class NormativeTaxonomyCategory {

    @Id
    private UUID id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "taxonomy_version_id")
    private NormativeTaxonomyVersion taxonomyVersion;

    @Column(nullable = false)
    private String categoryCode;

    @Column(nullable = false, length = 300)
    private String name;

    private Integer sortOrder;

    public NormativeTaxonomyCategory() {
    }

    @PrePersist
    public void generateId() {
        if (id == null) {
            id = UUID.randomUUID();
        }
    }

    public UUID getId() { return id; }
    public NormativeTaxonomyVersion getTaxonomyVersion() { return taxonomyVersion; }
    public void setTaxonomyVersion(NormativeTaxonomyVersion taxonomyVersion) { this.taxonomyVersion = taxonomyVersion; }
    public String getCategoryCode() { return categoryCode; }
    public void setCategoryCode(String categoryCode) { this.categoryCode = categoryCode; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public Integer getSortOrder() { return sortOrder; }
    public void setSortOrder(Integer sortOrder) { this.sortOrder = sortOrder; }
}
