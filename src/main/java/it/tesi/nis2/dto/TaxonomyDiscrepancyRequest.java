package it.tesi.nis2.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import it.tesi.nis2.entity.MappingStatus;

/**
 * Compilazione di una riga della tabella delle discrepanze: esito, elemento del modello,
 * adattamento e motivazione.
 */
public record TaxonomyDiscrepancyRequest(

    @NotNull
    MappingStatus mappingStatus,

    @Size(max = 2000)
    String modelElement,

    @Size(max = 5000)
    String adaptation,

    @NotBlank
    @Size(max = 5000)
    String rationale

) {}