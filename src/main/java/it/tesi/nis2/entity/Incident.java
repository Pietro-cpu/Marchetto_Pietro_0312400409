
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
//Indica che la classe è un'entità gestita da JPA
@Entity
//Specifica il nome della tabella nel database
@Table(name = "incidents")
public class Incident {
//Identifica la chiave primaria
    @Id
    private UUID id;
//Configura una colonna
    @Column(nullable = false, length = 150)
    private String title;
    @Column(nullable = false, length = 3000)
    private String description;
//Salva un enum come testo
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private AffectedService affectedService;

    @Column(nullable = false)
    private OffsetDateTime detectedAt;

    @Column(nullable = false)
    private OffsetDateTime awareAt;

    private Integer outageMinutes;
    @Column(nullable = false)
    private Integer affectedUsers;
    private Boolean confidentialityImpact;
    private Boolean integrityImpact;
    private Boolean availabilityImpact;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private IncidentStatus status;

    @Column(nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    // Esito dell'ultima valutazione di significatività: null = non ancora valutato
    private Boolean significant;

    private OffsetDateTime significanceEvaluatedAt;

    public Incident() {
    }
//Esegue un metodo prima del primo salvataggio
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

