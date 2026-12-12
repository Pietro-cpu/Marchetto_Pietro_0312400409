package it.tesi.nis2.dto;

import java.util.UUID;

import it.tesi.nis2.entity.AffectedService;

/**
 * Esito della valutazione di significatività, con il dettaglio di ciascun
 * criterio per rendere la decisione spiegabile all'operatore.
 */
public record SignificanceEvaluationResponse(
    UUID incidentId,
    AffectedService affectedService,
    boolean significant,
    boolean outageThresholdReached,
    boolean affectedUsersThresholdReached,
    boolean confidentialityBreachTriggered,
    Integer outageMinutes,
    Integer affectedUsers,
    Integer outageThresholdMinutes,
    Integer affectedUsersThreshold,
    String message
) {
}
