
package it.tesi.nis2.entity;

import java.util.UUID;

import jakarta.persistence.*;

/**
 * Categoria di una tassonomia normativa (primo livello del modello a due livelli
 * categoria → voce). Per le fonti con un solo livello si usa una categoria unica.
 */
@Entity
@Table(name = "normative_taxonomy_categories")
public class NormativeTaxonomyCategory {

    @Id
    private UUID id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "taxonomy_version_id")
    private NormativeTaxonomyVersion taxonomyVersion;

    /**
     * Codice della categoria (per il DPCM 111/2025 codici sintetici ICP-CAT-n, vedi tabella delle discrepanze).
     */
    @Column(nullable = false)
    private String categoryCode;

    @Column(nullable = false, length = 300)
    private String name;

    /**
     * Ordine di visualizzazione, come nel documento ufficiale.
     */
    private Integer sortOrder;

    public NormativeTaxonomyCategory() {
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
    public NormativeTaxonomyVersion getTaxonomyVersion() { return taxonomyVersion; }
    public void setTaxonomyVersion(NormativeTaxonomyVersion taxonomyVersion) { this.taxonomyVersion = taxonomyVersion; }
    public String getCategoryCode() { return categoryCode; }
    public void setCategoryCode(String categoryCode) { this.categoryCode = categoryCode; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public Integer getSortOrder() { return sortOrder; }
    public void setSortOrder(Integer sortOrder) { this.sortOrder = sortOrder; }
}
