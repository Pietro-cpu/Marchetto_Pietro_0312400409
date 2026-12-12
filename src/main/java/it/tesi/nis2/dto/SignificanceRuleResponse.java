package it.tesi.nis2.dto;

import java.util.UUID;

import it.tesi.nis2.entity.AffectedService;
import it.tesi.nis2.entity.SignificanceRule;

public record SignificanceRuleResponse(
    UUID id,
    AffectedService affectedService,
    Integer outageThresholdMinutes,
    Integer affectedUsersThreshold,
    Boolean confidentialityBreachSignificant,
    Boolean active
) {
    public static SignificanceRuleResponse fromEntity(SignificanceRule rule) {
        return new SignificanceRuleResponse(
            rule.getId(),
            rule.getAffectedService(),
            rule.getOutageThresholdMinutes(),
            rule.getAffectedUsersThreshold(),
            rule.getConfidentialityBreachSignificant(),
            rule.getActive()
        );
    }
}
