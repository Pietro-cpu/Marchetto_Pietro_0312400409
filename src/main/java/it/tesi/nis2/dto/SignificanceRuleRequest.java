package it.tesi.nis2.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record SignificanceRuleRequest(

    @NotNull
    @Min(0)
    Integer outageThresholdMinutes,

    @NotNull
    @Min(0)
    Integer affectedUsersThreshold,

    @NotNull
    Boolean active

) {}