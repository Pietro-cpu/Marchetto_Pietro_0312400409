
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

    // Bacino di utenza del servizio: base del calcolo percentuale.
    @Column(name = "served_users", nullable = false)
    private Integer servedUsers;

    // Percentuale minima (1-100) di utenti impattati sul bacino del servizio.
    // Vale INSIEME alla soglia di durata.
    @Column(name = "affected_users_threshold_percent", nullable = false)
    private Integer affectedUsersThresholdPercent;

    // Se true, una perdita di riservatezza confermata dei dati trattati dal
    // servizio rende l'incidente significativo indipendentemente da durata e utenti.
    @Column(name = "confidentiality_breach_significant", nullable = false)
    private Boolean confidentialityBreachSignificant = false;

    // Se true, una perdita di integrità confermata dei dati trattati dal
    // servizio rende l'incidente significativo indipendentemente da durata e utenti.
    @Column(name = "integrity_breach_significant", nullable = false)
    private Boolean integrityBreachSignificant = false;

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

    public Integer getServedUsers() {
        return servedUsers;
    }

    public void setServedUsers(Integer servedUsers) {
        this.servedUsers = servedUsers;
    }

    public Integer getAffectedUsersThresholdPercent() {
        return affectedUsersThresholdPercent;
    }

    public void setAffectedUsersThresholdPercent(Integer affectedUsersThresholdPercent) {
        this.affectedUsersThresholdPercent = affectedUsersThresholdPercent;
    }

    /** Numero minimo di utenti impattati che raggiunge la soglia percentuale. */
    public int minimumAffectedUsers() {
        long product = (long) servedUsers * affectedUsersThresholdPercent;
        return (int) ((product + 99) / 100);
    }

    public Boolean getIntegrityBreachSignificant() {
        return integrityBreachSignificant;
    }

    public void setIntegrityBreachSignificant(Boolean value) {
        this.integrityBreachSignificant = value;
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
