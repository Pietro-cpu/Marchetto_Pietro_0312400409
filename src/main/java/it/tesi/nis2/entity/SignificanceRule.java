
package it.tesi.nis2.entity;

import jakarta.persistence.*;
import java.util.UUID;

@Entity
@Table(
    name = "significance_rules",
    uniqueConstraints = {
        @UniqueConstraint(columnNames = "affected_service")
    }
)
public class SignificanceRule {

    @Id
    private UUID id;

    @Enumerated(EnumType.STRING)
    @Column(name = "affected_service", nullable = false)
    private AffectedService affectedService;

    @Column(name = "outage_threshold_minutes", nullable = false)
    private Integer outageThresholdMinutes;

    @Column(name = "affected_users_threshold", nullable = false)
    private Integer affectedUsersThreshold;

    // Se true, qualsiasi perdita di riservatezza dei dati trattati dal servizio
    // (es. dati sanitari, credenziali) rende l'incidente significativo
    // indipendentemente da durata e utenti impattati.
    @Column(name = "confidentiality_breach_significant", nullable = false)
    private Boolean confidentialityBreachSignificant = false;

    @Column(nullable = false)
    private Boolean active;

    public SignificanceRule() {
    }

    @PrePersist
    public void generateId() {
        if (id == null) {
            id = UUID.randomUUID();
        }
    }

    public UUID getId() {
        return id;
    }

    public AffectedService getAffectedService() {
        return affectedService;
    }

    public void setAffectedService(AffectedService affectedService) {
        this.affectedService = affectedService;
    }

    public Integer getOutageThresholdMinutes() {
        return outageThresholdMinutes;
    }

    public void setOutageThresholdMinutes(Integer outageThresholdMinutes) {
        this.outageThresholdMinutes = outageThresholdMinutes;
    }

    public Integer getAffectedUsersThreshold() {
        return affectedUsersThreshold;
    }

    public void setAffectedUsersThreshold(Integer affectedUsersThreshold) {
        this.affectedUsersThreshold = affectedUsersThreshold;
    }

    public Boolean getConfidentialityBreachSignificant() {
        return confidentialityBreachSignificant;
    }

    public void setConfidentialityBreachSignificant(Boolean value) {
        this.confidentialityBreachSignificant = value;
    }

    public Boolean getActive() {
        return active;
    }

    public void setActive(Boolean active) {
        this.active = active;
    }
}
