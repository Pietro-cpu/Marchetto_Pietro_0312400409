package it.tesi.nis2.entity;

import java.time.LocalDateTime;
import java.util.UUID;

import jakarta.persistence.*;

@Entity
@Table(
    name = "taxonomy_discrepancies",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uk_discrepancy_entry",
            columnNames = "entry_id"
        )
    }
)
public class TaxonomyDiscrepancy {

    @Id
    @GeneratedValue
    private UUID id;

    @OneToOne(optional = false)
    @JoinColumn(name = "entry_id", nullable = false)
    private NormativeTaxonomyEntry entry;

    @Column(nullable = false, length = 500)
    private String sourceReference;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private MappingStatus mappingStatus;

    @Column(columnDefinition = "TEXT")
    private String modelElement;

    @Column(columnDefinition = "TEXT")
    private String adaptation;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String rationale;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    @Column(nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        if (id == null) {
            id = UUID.randomUUID();
        }
        createdAt = LocalDateTime.now();
        updatedAt = createdAt;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public UUID getId() {
        return id;
    }

    public NormativeTaxonomyEntry getEntry() {
        return entry;
    }

    public void setEntry(NormativeTaxonomyEntry entry) {
        this.entry = entry;
    }

    public String getSourceReference() {
        return sourceReference;
    }

    public void setSourceReference(String sourceReference) {
        this.sourceReference = sourceReference;
    }

    public MappingStatus getMappingStatus() {
        return mappingStatus;
    }

    public void setMappingStatus(MappingStatus mappingStatus) {
        this.mappingStatus = mappingStatus;
    }

    public String getModelElement() {
        return modelElement;
    }

    public void setModelElement(String modelElement) {
        this.modelElement = modelElement;
    }

    public String getAdaptation() {
        return adaptation;
    }

    public void setAdaptation(String adaptation) {
        this.adaptation = adaptation;
    }

    public String getRationale() {
        return rationale;
    }

    public void setRationale(String rationale) {
        this.rationale = rationale;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}