package it.tesi.nis2.validation;

import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import org.springframework.stereotype.Component;

import it.tesi.nis2.entity.ObligationType;

/**
 * Validazione lato server dei documenti di adempimento, differenziata per
 * tipo di adempimento sulla base del catalogo {@link ObligationField}.
 *
 * <p>Si applicano due livelli:
 * <ul>
 *   <li><b>bozza</b>: si controllano solo i campi inviati dall'operatore
 *       (campo esistente, previsto per l'adempimento, compilabile dall'operatore,
 *       tipo corretto). I campi mancanti sono ammessi;</li>
 *   <li><b>finalizzazione</b>: si controlla il documento completo (dati
 *       operatore + dati riusati da incidente e classificazione) e ogni campo
 *       {@link Requirement#REQUIRED} deve essere presente e valido.</li>
 * </ul>
 */
@Component
public class ObligationDocumentValidator {

    private static final Pattern EMAIL =
        Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    /** Validazione dei soli campi inviati dall'operatore in una bozza. */
    public void validateDraft(ObligationType type, Map<String, Object> operatorFields) {

        List<FieldViolation> violations = new ArrayList<>();

        operatorFields.forEach((key, value) -> {

            var field = ObligationField.byKey(key);

            if (field.isEmpty()) {
                violations.add(new FieldViolation(key, key, "UNKNOWN_FIELD",
                    "Campo non previsto dal modello dei documenti"));
                return;
            }

            ObligationField f = field.get();

            if (!f.isApplicableTo(type)) {
                violations.add(new FieldViolation(key, f.getLabel(), "NOT_APPLICABLE",
                    "Campo non previsto per l'adempimento: " + type.label()));
                return;
            }

            if (f.getSource() != FieldSource.OPERATOR) {
                violations.add(new FieldViolation(key, f.getLabel(), "READ_ONLY",
                    "Campo ricavato automaticamente da: " + f.getSource().getLabel()));
                return;
            }

            if (!isEmpty(value)) {
                checkType(f, value).ifPresent(violations::add);
            }
        });

        throwIfAny(type, violations);
    }

    /** Validazione completa del documento risolto, prima della finalizzazione. */
    public void validateForFinalization(ObligationType type, Map<String, Object> resolvedFields) {

        throwIfAny(type, collectFinalizationViolations(type, resolvedFields));
    }

    /** Restituisce le violazioni senza sollevare eccezioni (usato anche dalla UI). */
    public List<FieldViolation> collectFinalizationViolations(
            ObligationType type, Map<String, Object> resolvedFields) {

        List<FieldViolation> violations = new ArrayList<>();

        for (ObligationField field : ObligationField.applicableTo(type)) {

            Object value = resolvedFields.get(field.getKey());

            if (isEmpty(value)) {
                if (field.requirementFor(type) == Requirement.REQUIRED) {
                    violations.add(new FieldViolation(field.getKey(), field.getLabel(),
                        "MISSING", "Campo obbligatorio per la " + type.label()));
                }
                continue;
            }

            checkType(field, value).ifPresent(violations::add);
        }

        return violations;
    }

    /**
     * Controlla che il valore abbia il tipo previsto dal catalogo (testo, e-mail, booleano, intero non
     * negativo, data/ora ISO-8601, valore di un elenco). Se non è valido restituisce la violazione
     * con un messaggio che indica cosa era atteso.
     */
    private java.util.Optional<FieldViolation> checkType(ObligationField field, Object value) {

        boolean valid = switch (field.getType()) {
            case TEXT -> value instanceof String;
            case EMAIL -> value instanceof String s && EMAIL.matcher(s.trim()).matches();
            case BOOLEAN -> value instanceof Boolean;
            case INTEGER -> value instanceof Number n
                && n.doubleValue() == Math.rint(n.doubleValue())
                && n.longValue() >= 0;
            case DATETIME -> value instanceof String s && isDateTime(s);
            case CHOICE -> value instanceof String s && field.getAllowedValues().contains(s);
        };

        if (valid) {
            return java.util.Optional.empty();
        }

        String expected = switch (field.getType()) {
            case TEXT -> "un testo";
            case EMAIL -> "un indirizzo e-mail valido";
            case BOOLEAN -> "un valore booleano (true/false)";
            case INTEGER -> "un intero non negativo";
            case DATETIME -> "una data/ora ISO-8601";
            case CHOICE -> "uno dei valori " + field.getAllowedValues();
        };

        String code = field.getType() == FieldType.CHOICE || field.getType() == FieldType.EMAIL
            ? "INVALID_VALUE" : "INVALID_TYPE";

        return java.util.Optional.of(new FieldViolation(field.getKey(), field.getLabel(),
            code, "Valore non valido: atteso " + expected));
    }

    /**
     * Vero se il testo è una data/ora ISO-8601 con fuso orario (es. 2026-12-01T10:00:00+01:00).
     */
    private static boolean isDateTime(String value) {
        try {
            OffsetDateTime.parse(value);
            return true;
        } catch (DateTimeParseException e) {
            return false;
        }
    }

    /**
     * Un campo è considerato vuoto se manca oppure contiene solo spazi.
     */
    static boolean isEmpty(Object value) {
        return value == null || (value instanceof String s && s.isBlank());
    }

    /**
     * Se ci sono violazioni solleva l'eccezione che le riporta tutte insieme (HTTP 422).
     */
    private static void throwIfAny(ObligationType type, List<FieldViolation> violations) {
        if (!violations.isEmpty()) {
            throw new ObligationValidationException(type, violations);
        }
    }
}
