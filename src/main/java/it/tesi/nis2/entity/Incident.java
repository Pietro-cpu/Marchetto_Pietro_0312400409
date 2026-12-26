
package it.tesi.nis2.entity;

import java.time.OffsetDateTime;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
/**
 * Scheda dell'incidente (tabella {@code incidents}).
 * <p>
 * Contiene i dati comuni ai tre adempimenti: servizio coinvolto, orari, durata
 * dell'interruzione, utenti impattati e impatto su riservatezza, integrità e
 * disponibilità. Questi valori sono copiati automaticamente in ogni documento di
 * adempimento, così l'operatore li inserisce una sola volta.
 */
@Entity
@Table(name = "incidents")
public class Incident {
    /**
     * Identificativo univoco, generato prima del primo salvataggio.
     */
    @Id
    private UUID id;
    /**
     * Titolo breve dell'incidente.
     */
    @Column(nullable = false, length = 150)
    private String title;
    /**
     * Descrizione libera dell'evento.
     */
    @Column(nullable = false, length = 3000)
    private String description;
    /**
     * Servizio critico coinvolto: determina quale regola di significatività si applica.
     */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private AffectedService affectedService;

    /**
     * Momento in cui l'evento è stato rilevato (non può essere nel futuro).
     */
    @Column(nullable = false)
    private OffsetDateTime detectedAt;

    /**
     * Momento della presa di conoscenza dell'incidente: da qui decorrono i termini di 24 e 72 ore.
     * Non può precedere il rilevamento.
     */
    @Column(nullable = false)
    private OffsetDateTime awareAt;

    /**
     * Durata dell'interruzione del servizio in minuti (null se il servizio non si è interrotto).
     */
    private Integer outageMinutes;
    /**
     * Numero di utenti impattati; aggiornabile durante la gestione se l'impatto cambia.
     */
    @Column(nullable = false)
    private Integer affectedUsers;
    /**
     * Perdita di riservatezza confermata (es. esfiltrazione di dati sanitari).
     */
    private Boolean confidentialityImpact;
    /**
     * Perdita di integrità confermata (es. dati clinici alterati).
     */
    private Boolean integrityImpact;
    /**
     * Perdita di disponibilità (servizio non utilizzabile).
     */
    private Boolean availabilityImpact;

    /**
     * Stato di gestione: OPEN, UNDER_ASSESSMENT, CLOSED.
     */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private IncidentStatus status;

    /**
     * Momento della registrazione nel sistema (non modificabile).
     */
    @Column(nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    /**
     * Esito dell'ultima valutazione di significatività: null = non ancora valutato.
     */
    private Boolean significant;

    /**
     * Momento dell'ultima valutazione di significatività.
     */
    private OffsetDateTime significanceEvaluatedAt;

    /**
     * Costruttore vuoto richiesto da JPA.
     */
    public Incident() {
    }
    /**
     * Valori iniziali impostati da JPA subito prima del primo salvataggio (INSERT).
     */
    @PrePersist
    protected void onCreate() {
        if (id == null) {
            id = UUID.randomUUID();
        }

        if (createdAt == null) {
            createdAt = OffsetDateTime.now();
        }

        if (status == null) {
            status = IncidentStatus.OPEN;
        }
    }

    public UUID getId() { return id; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public AffectedService getAffectedService() { return affectedService; }
    public OffsetDateTime getDetectedAt() { return detectedAt; }
    public OffsetDateTime getAwareAt() { return awareAt; }
    public Integer getOutageMinutes() { return outageMinutes; }
    public Integer getAffectedUsers() {
        return affectedUsers;
    }
    public Boolean getConfidentialityImpact() { return confidentialityImpact; }
    public Boolean getIntegrityImpact() { return integrityImpact; }
    public Boolean getAvailabilityImpact() { return availabilityImpact; }
    public IncidentStatus getStatus() { return status; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public Boolean getSignificant() { return significant; }
    public OffsetDateTime getSignificanceEvaluatedAt() { return significanceEvaluatedAt; }

    public void setId(UUID id) { this.id = id; }
    public void setStatus(IncidentStatus status) { this.status = status; }
    public void setSignificant(Boolean significant) { this.significant = significant; }
    public void setSignificanceEvaluatedAt(OffsetDateTime value) {
        this.significanceEvaluatedAt = value;
    }

    public void setTitle(String title) { this.title = title; }
    public void setDescription(String description) { this.description = description; }
    public void setAffectedService(AffectedService affectedService) {
        this.affectedService = affectedService;
    }
    public void setDetectedAt(OffsetDateTime detectedAt) {
        this.detectedAt = detectedAt;
    }
    public void setAwareAt(OffsetDateTime awareAt) {
        this.awareAt = awareAt;
    }
    public void setOutageMinutes(Integer outageMinutes) {
        this.outageMinutes = outageMinutes;
    }

    public void setAffectedUsers(Integer affectedUsers) {
    	this.affectedUsers = affectedUsers;
    }
    public void setConfidentialityImpact(Boolean value) {
        this.confidentialityImpact = value;
    }
    public void setIntegrityImpact(Boolean value) {
        this.integrityImpact = value;
    }
    public void setAvailabilityImpact(Boolean value) {
        this.availabilityImpact = value;
    }
}

