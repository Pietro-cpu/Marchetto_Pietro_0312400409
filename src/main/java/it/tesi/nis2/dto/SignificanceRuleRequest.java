package it.tesi.nis2.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record SignificanceRuleRequest(

    @NotNull
    @Min(1)
    Integer outageThresholdMinutes,

    @NotNull
    @Min(1)
    Integer servedUsers,

    @NotNull
    @Min(1)
    @Max(100)
    Integer affectedUsersThresholdPercent,

    @NotNull
    Boolean confidentialityBreachSignificant,

    @NotNull
    Boolean integrityBreachSignificant,

    @NotNull
    Boolean active

) {}
