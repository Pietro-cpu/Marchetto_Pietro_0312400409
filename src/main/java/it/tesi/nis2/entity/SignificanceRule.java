
package it.tesi.nis2.entity;

import jakarta.persistence.*;
import java.util.UUID;

/**
 * Regola di significatività di un servizio critico (tabella {@code significance_rules}).
 * <p>
 * Un incidente sul servizio è significativo se: (durata ≥ soglia di durata E utenti
 * impattati ≥ soglia percentuale del bacino) OPPURE perdita di riservatezza confermata
 * OPPURE perdita di integrità confermata. La regola è applicata da
 * {@code SignificanceEvaluationService}; i valori sono modificabili dall'interfaccia.
 */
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

    /**
     * Servizio a cui si applica la regola (una regola per servizio).
     */
    @Enumerated(EnumType.STRING)
    @Column(name = "affected_service", nullable = false)
    private AffectedService affectedService;

    /**
     * Durata minima dell'interruzione, in minuti, perché il criterio di durata sia raggiunto.
     */
    @Column(name = "outage_threshold_minutes", nullable = false)
    private Integer outageThresholdMinutes;

    /**
     * Bacino di utenza del servizio: base del calcolo percentuale.
     */
    @Column(name = "served_users", nullable = false)
    private Integer servedUsers;

    /**
     * Percentuale minima (1-100) di utenti impattati sul bacino. Vale INSIEME alla soglia di durata.
     */
    @Column(name = "affected_users_threshold_percent", nullable = false)
    private Integer affectedUsersThresholdPercent;

    /**
     * Se true, una perdita di riservatezza confermata rende l'incidente significativo
     * indipendentemente da durata e utenti.
     */
    @Column(name = "confidentiality_breach_significant", nullable = false)
    private Boolean confidentialityBreachSignificant = false;

    /**
     * Se true, una perdita di integrità confermata rende l'incidente significativo
     * indipendentemente da durata e utenti.
     */
    @Column(name = "integrity_breach_significant", nullable = false)
    private Boolean integrityBreachSignificant = false;

    /**
     * Regola attiva: se disattivata il servizio non ha criteri di disponibilità.
     */
    @Column(nullable = false)
    private Boolean active;

    /**
     * Costruttore vuoto richiesto da JPA.
     */
    public SignificanceRule() {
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

    /**
     * Numero minimo di utenti impattati che raggiunge la soglia percentuale.
     * <p>
     * Calcolo in aritmetica intera con arrotondamento per eccesso: ⌈bacino × percentuale / 100⌉.
     * Esempio: 3.000 operatori al 10% → 300.
     */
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
