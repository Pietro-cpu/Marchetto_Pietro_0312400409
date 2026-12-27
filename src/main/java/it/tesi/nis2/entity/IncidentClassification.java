
package it.tesi.nis2.entity;

import java.time.OffsetDateTime;
import java.util.UUID;

import jakarta.persistence.*;

/**
 * Classificazione corrente dell'incidente su una voce della tassonomia (tabella
 * {@code incident_classifications}); al massimo una per incidente.
 * <p>
 * La voce è identificata da {@code taxonomyId} + {@code entryCode} senza chiave esterna
 * verso la tassonomia: così si possono caricare nuove versioni della tassonomia senza
 * toccare le classificazioni storiche. Per lo stesso motivo il testo ufficiale della voce
 * è copiato in {@code descriptionSnapshot}.
 */
@Entity
@Table(name = "incident_classifications")
public class IncidentClassification {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @OneToOne
    @JoinColumn(name = "incident_id", nullable = false, unique = true)
    private Incident incident;

    /**
     * Tassonomia di riferimento (es. DPCM-111-2025-ICP).
     */
    @Column(nullable = false)
    private String taxonomyId;

    /**
     * Codice della voce (es. ICP-A-1).
     */
    @Column(nullable = false)
    private String entryCode;

    /**
     * Copia del testo ufficiale della voce al momento della classificazione.
     */
    @Column(columnDefinition = "TEXT")
    private String descriptionSnapshot;

    /**
     * Momento della classificazione (aggiornato a ogni riclassificazione).
     */
    @Column(nullable = false)
    private OffsetDateTime classifiedAt;

    public UUID getId() {
        return id;
    }

    public Incident getIncident() {
        return incident;
    }

    public void setIncident(Incident incident) {
        this.incident = incident;
    }

    public String getTaxonomyId() {
        return taxonomyId;
    }

    public void setTaxonomyId(String taxonomyId) {
        this.taxonomyId = taxonomyId;
    }

    public String getEntryCode() {
        return entryCode;
    }

    public void setEntryCode(String entryCode) {
        this.entryCode = entryCode;
    }

    public String getDescriptionSnapshot() {
        return descriptionSnapshot;
    }

    public void setDescriptionSnapshot(String descriptionSnapshot) {
        this.descriptionSnapshot = descriptionSnapshot;
    }

    public OffsetDateTime getClassifiedAt() {
        return classifiedAt;
    }

    public void setClassifiedAt(OffsetDateTime classifiedAt) {
        this.classifiedAt = classifiedAt;
    }
}
