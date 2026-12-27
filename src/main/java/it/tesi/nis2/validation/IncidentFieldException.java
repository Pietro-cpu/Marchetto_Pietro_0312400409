package it.tesi.nis2.validation;

import java.util.Map;

/**
 * Errore di coerenza fra campi della scheda incidente, restituito come HTTP 400
 * con l'elenco dei campi coinvolti (stesso formato della validazione dei singoli campi).
 */
public class IncidentFieldException extends RuntimeException {

    private final Map<String, String> errors;

    public IncidentFieldException(String message, Map<String, String> errors) {
        super(message);
        this.errors = Map.copyOf(errors);
    }

    public Map<String, String> getErrors() {
        return errors;
    }
}
