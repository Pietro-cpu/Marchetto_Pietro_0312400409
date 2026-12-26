
package it.tesi.nis2.dto;

import java.time.OffsetDateTime;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

import it.tesi.nis2.entity.AffectedService;

public record IncidentRequest(

    @NotBlank
    @Size(max = 150)
    String title,

    @NotBlank
    @Size(max = 3000)
    String description,

    @NotNull
    AffectedService affectedService,

    @NotNull
    @PastOrPresent(message = "non può essere nel futuro")
    OffsetDateTime detectedAt,

    @NotNull
    @PastOrPresent(message = "non può essere nel futuro")
    OffsetDateTime awareAt,

    @NotNull
    @Min(0)
    Integer outageMinutes,
    @Min(0)
    @NotNull
    Integer affectedUsers,
    Boolean confidentialityImpact,

    Boolean integrityImpact,

    Boolean availabilityImpact,

    // Solo per la modifica: motivazione registrata nello storico
    // (obbligatoria se almeno un documento è già stato trasmesso)
    @Size(max = 2000)
    String changeReason

) {}
