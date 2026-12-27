
package it.tesi.nis2.entity;

import java.time.LocalDate;
import java.util.UUID;

import jakarta.persistence.*;

/**
 * Versione di una tassonomia normativa (tabella {@code normative_taxonomy_versions}).
 * <p>
 * Ogni file JSON in {@code resources/taxonomies/official} diventa una versione, identificata da
 * {@code taxonomyId}. Le versioni non vengono modificate: una nuova tassonomia si carica
 * come nuova versione, con la propria data di acquisizione.
 */
@Entity
@Table(name = "normative_taxonomy_versions")
public class NormativeTaxonomyVersion {

    @Id
    private UUID id;

    /**
     * Identificativo leggibile e univoco della versione (es. DPCM-111-2025-ICP).
     */
    @Column(nullable = false, unique = true)
    private String taxonomyId;

    /**
     * Titolo, atto di origine, pubblicazione e allegato, come indicati nel documento ufficiale.
     */
    @Column(nullable = false)
    private String title;

    @Column(nullable = false)
    private String sourceDocument;

    private String publication;

    /**
     * Data da cui la tassonomia è applicabile.
     */
    private LocalDate effectiveDate;

    private String annex;

    /**
     * Indirizzo da cui è stato scaricato il documento ufficiale.
     */
    @Column(length = 1000)
    private String sourceUrl;

    /**
     * Data di acquisizione del documento ufficiale (richiesta dalla traccia).
     */
    private LocalDate acquiredAt;

    /**
     * Impronta SHA-256 del file sorgente importato: se il file cambia, l'avvio lo segnala.
     */
    @Column(length = 64)
    private String sourceSha256;

    /**
     * Momento dell'importazione nel database.
     */
    private java.time.OffsetDateTime importedAt;

    /**
     * Costruttore vuoto richiesto da JPA.
     */
    public NormativeTaxonomyVersion() {
    }

    /**
     * Genera l'identificativo prima del primo salvataggio.
     */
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
