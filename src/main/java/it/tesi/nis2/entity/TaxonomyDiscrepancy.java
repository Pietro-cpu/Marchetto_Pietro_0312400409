package it.tesi.nis2.entity;

import java.time.LocalDateTime;
import java.util.UUID;

import jakarta.persistence.*;

/**
 * Riga della tabella delle discrepanze (tabella {@code taxonomy_discrepancies}): una per voce
 * ufficiale, con l'esito del confronto fra la fonte e il modello adottato.
 */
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

    /**
     * Riferimento alla voce di origine nel documento ufficiale.
     */
    @Column(nullable = false, length = 500)
    private String sourceReference;

    /**
     * Esito: mappatura diretta, parziale (adattamento) o assente.
     */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private MappingStatus mappingStatus;

    /**
     * Elemento del modello che rappresenta la voce.
     */
    @Column(columnDefinition = "TEXT")
    private String modelElement;

    /**
     * Adattamento scelto, se la voce non si mappa direttamente.
     */
    @Column(columnDefinition = "TEXT")
    private String adaptation;

    /**
     * Motivazione dell'adattamento o della mappatura.
     */
    @Column(nullable = false, columnDefinition = "TEXT")
    private String rationale;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    @Column(nullable = false)
    private LocalDateTime updatedAt;

    /**
     * Imposta identificativo e date prima del primo salvataggio.
     */
    @PrePersist
    protected void onCreate() {
        if (id == null) {
            id = UUID.randomUUID();
        }
        createdAt = LocalDateTime.now();
        updatedAt = createdAt;
    }

    /**
     * Aggiorna la data di modifica a ogni salvataggio successivo.
     */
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