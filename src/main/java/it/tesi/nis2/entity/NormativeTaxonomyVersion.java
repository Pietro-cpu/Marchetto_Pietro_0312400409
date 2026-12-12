
package it.tesi.nis2.entity;

import java.time.LocalDate;
import java.util.UUID;

import jakarta.persistence.*;

@Entity
@Table(name = "normative_taxonomy_versions")
public class NormativeTaxonomyVersion {

    @Id
    private UUID id;

    @Column(nullable = false, unique = true)
    private String taxonomyId;

    @Column(nullable = false)
    private String title;

    @Column(nullable = false)
    private String sourceDocument;

    private String publication;

    private LocalDate effectiveDate;

    private String annex;

    @Column(length = 1000)
    private String sourceUrl;

    private LocalDate acquiredAt;

    // Impronta del file sorgente importato e momento dell'importazione
    @Column(length = 64)
    private String sourceSha256;

    private java.time.OffsetDateTime importedAt;

    public NormativeTaxonomyVersion() {
    }

    @PrePersist
    public void generateId() {
        if (id == null) {
            id = UUID.randomUUID();
        }
    }

    public UUID getId() { return id; }
    public String getTaxonomyId() { return taxonomyId; }
    public void setTaxonomyId(String taxonomyId) { this.taxonomyId = taxonomyId; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getSourceDocument() { return sourceDocument; }
    public void setSourceDocument(String sourceDocument) { this.sourceDocument = sourceDocument; }
    public String getPublication() { return publication; }
    public void setPublication(String publication) { this.publication = publication; }
    public LocalDate getEffectiveDate() { return effectiveDate; }
    public void setEffectiveDate(LocalDate effectiveDate) { this.effectiveDate = effectiveDate; }
    public String getAnnex() { return annex; }
    public void setAnnex(String annex) { this.annex = annex; }
    public String getSourceUrl() { return sourceUrl; }
    public void setSourceUrl(String sourceUrl) { this.sourceUrl = sourceUrl; }
    public LocalDate getAcquiredAt() { return acquiredAt; }
    public void setAcquiredAt(LocalDate acquiredAt) { this.acquiredAt = acquiredAt; }
    public String getSourceSha256() { return sourceSha256; }
    public void setSourceSha256(String value) { this.sourceSha256 = value; }
    public java.time.OffsetDateTime getImportedAt() { return importedAt; }
    public void setImportedAt(java.time.OffsetDateTime value) { this.importedAt = value; }
}
