package it.tesi.nis2.dto;

import java.util.UUID;

import it.tesi.nis2.entity.AffectedService;
import it.tesi.nis2.entity.SignificanceRule;

public record SignificanceRuleResponse(
    UUID id,
    AffectedService affectedService,
    Integer outageThresholdMinutes,
    Integer servedUsers,
    Integer affectedUsersThresholdPercent,
    Integer minimumAffectedUsers,
    Boolean confidentialityBreachSignificant,
    Boolean integrityBreachSignificant,
    Boolean active
) {
    public static SignificanceRuleResponse fromEntity(SignificanceRule rule) {
        return new SignificanceRuleResponse(
            rule.getId(),
            rule.getAffectedService(),
            rule.getOutageThresholdMinutes(),
            rule.getServedUsers(),
            rule.getAffectedUsersThresholdPercent(),
            rule.minimumAffectedUsers(),
            rule.getConfidentialityBreachSignificant(),
            rule.getIntegrityBreachSignificant(),
            rule.getActive()
        );
    }
}
