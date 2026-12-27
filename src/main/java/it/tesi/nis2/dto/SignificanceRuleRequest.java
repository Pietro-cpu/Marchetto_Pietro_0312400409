package it.tesi.nis2.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/**
 * Nuovi valori di una regola di significatività, validati prima del salvataggio
 * (es. percentuale fra 1 e 100, bacino di utenti positivo).
 */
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
