package it.tesi.nis2.dto;

import java.util.UUID;

import it.tesi.nis2.entity.AffectedService;

/**
 * Esito della valutazione di significatività, con il dettaglio di ciascun
 * criterio per rendere la decisione spiegabile all'operatore.
 *
 * <p>{@code availabilityCriterionMet} è vero solo se sono raggiunte
 * entrambe le soglie (durata e percentuale di utenti).
 */
public record SignificanceEvaluationResponse(
    UUID incidentId,
    AffectedService affectedService,
    boolean significant,
    boolean outageThresholdReached,
    boolean affectedUsersThresholdReached,
    boolean availabilityCriterionMet,
    boolean confidentialityBreachTriggered,
    boolean integrityBreachTriggered,
    Integer outageMinutes,
    Integer affectedUsers,
    double affectedUsersPercent,
    Integer outageThresholdMinutes,
    Integer servedUsers,
    Integer affectedUsersThresholdPercent,
    Integer minimumAffectedUsers,
    String message
) {
}
