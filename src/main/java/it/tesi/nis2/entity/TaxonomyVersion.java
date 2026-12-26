
package it.tesi.nis2.entity;

import java.time.LocalDateTime;
import java.util.UUID;

import jakarta.persistence.*;

/**
 * Versione della Tassonomia Cyber ACN importata dal file in formato MISP (machinetag.json).
 */
@Entity
@Table(name = "taxonomy_versions",
    uniqueConstraints = @UniqueConstraint(
        columnNames = {"namespace", "source_version"}))
public class TaxonomyVersion {

    @Id
    @GeneratedValue
    private UUID id;

    /**
     * Namespace MISP della tassonomia (per la TC-ACN: {@code acn}).
     */
    @Column(nullable = false)
    private String namespace;

    @Column(nullable = false)
    private String description;

    /**
     * Numero di versione dichiarato nel file sorgente.
     */
    @Column(name = "source_version", nullable = false)
    private Integer sourceVersion;

    @Column(name = "source_url", length = 1000)
    private String sourceUrl;

    /**
     * Data di acquisizione del file e momento dell'importazione.
     */
    @Column(name = "acquired_at", nullable = false)
    private LocalDateTime acquiredAt;

    @Column(name = "imported_at", nullable = false)
    private LocalDateTime importedAt;

    /**
     * Impronta SHA-256 del file importato.
     */
    @Column(name = "checksum", length = 64)
    private String checksum;

    public TaxonomyVersion() {
    }

    // Getter e setter
    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public String getNamespace() { return namespace; }
    public void setNamespace(String namespace) { this.namespace = namespace; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public Integer getSourceVersion() { return sourceVersion; }
    public void setSourceVersion(Integer sourceVersion) { this.sourceVersion = sourceVersion; }

    public String getSourceUrl() { return sourceUrl; }
    public void setSourceUrl(String sourceUrl) { this.sourceUrl = sourceUrl; }

    public LocalDateTime getAcquiredAt() { return acquiredAt; }
    public void setAcquiredAt(LocalDateTime acquiredAt) { this.acquiredAt = acquiredAt; }

    public LocalDateTime getImportedAt() { return importedAt; }
    public void setImportedAt(LocalDateTime importedAt) { this.importedAt = importedAt; }

    public String getChecksum() { return checksum; }
    public void setChecksum(String checksum) { this.checksum = checksum; }
}
