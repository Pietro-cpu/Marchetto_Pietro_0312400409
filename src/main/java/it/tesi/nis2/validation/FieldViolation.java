package it.tesi.nis2.validation;

/**
 * Singola violazione rilevata dalla validazione di un documento.
 *
 * @param field   chiave del campo (es. "contactEmail")
 * @param label   etichetta leggibile del campo
 * @param code    codice della violazione: MISSING, INVALID_TYPE, INVALID_VALUE,
 *                NOT_APPLICABLE, UNKNOWN_FIELD, READ_ONLY
 * @param message descrizione per l'operatore
 */
public record FieldViolation(
    String field,
    String label,
    String code,
    String message
) {}
