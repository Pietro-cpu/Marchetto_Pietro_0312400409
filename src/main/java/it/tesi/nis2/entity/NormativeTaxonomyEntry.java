
package it.tesi.nis2.entity;

import java.util.UUID;

import jakarta.persistence.*;

@Entity
@Table(
    name = "normative_taxonomy_entries",
    uniqueConstraints = @UniqueConstraint(
        columnNames = {"category_id", "entry_code"}
    )
)
public class NormativeTaxonomyEntry {

    @Id
    private UUID id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "category_id")
    private NormativeTaxonomyCategory category;

    @Column(nullable = false)
    private String entryCode;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String description;

    private Integer sortOrder;

    public NormativeTaxonomyEntry() {
    }

    @PrePersist
    public void generateId() {
        if (id == null) {
            id = UUID.randomUUID();
        }
    }

    public UUID getId() { return id; }
    public NormativeTaxonomyCategory getCategory() { return category; }
    public void setCategory(NormativeTaxonomyCategory category) { this.category = category; }
    public String getEntryCode() { return entryCode; }
    public void setEntryCode(String entryCode) { this.entryCode = entryCode; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public Integer getSortOrder() { return sortOrder; }
    public void setSortOrder(Integer sortOrder) { this.sortOrder = sortOrder; }
}
