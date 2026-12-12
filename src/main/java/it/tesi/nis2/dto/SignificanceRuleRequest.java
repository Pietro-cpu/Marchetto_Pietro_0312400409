package it.tesi.nis2.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record SignificanceRuleRequest(

    @NotNull
    @Min(1)
    Integer outageThresholdMinutes,

    @NotNull
    @Min(1)
    Integer affectedUsersThreshold,

    @NotNull
    Boolean confidentialityBreachSignificant,

    @NotNull
    Boolean active

) {}
