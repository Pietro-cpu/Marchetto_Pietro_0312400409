package it.tesi.nis2.validation;

import java.util.List;

import it.tesi.nis2.entity.ObligationType;

/**
 * Sollevata quando un documento di adempimento non rispetta i vincoli del
 * catalogo {@link ObligationField}. Viene tradotta in HTTP 422 con l'elenco
 * delle violazioni.
 */
public class ObligationValidationException extends RuntimeException {

    private final ObligationType obligationType;
    private final List<FieldViolation> violations;

    public ObligationValidationException(
            ObligationType obligationType,
            List<FieldViolation> violations) {
        super("Documento " + obligationType + " non valido: "
            + violations.size() + " violazioni");
        this.obligationType = obligationType;
        this.violations = List.copyOf(violations);
    }

    public ObligationType getObligationType() {
        return obligationType;
    }

    public List<FieldViolation> getViolations() {
        return violations;
    }
}
