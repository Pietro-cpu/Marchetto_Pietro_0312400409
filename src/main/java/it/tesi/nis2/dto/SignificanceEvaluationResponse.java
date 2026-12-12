
package it.tesi.nis2.dto;

import java.util.UUID;

import it.tesi.nis2.entity.AffectedService;

public record SignificanceEvaluationResponse(
    UUID incidentId,
    AffectedService affectedService,
    boolean significant,
    boolean outageThresholdReached,
    boolean affectedUsersThresholdReached,
    Integer outageMinutes,
    Integer affectedUsers,
    Integer outageThresholdMinutes,
    Integer affectedUsersThreshold,
    String message
) {
}
