package it.tesi.nis2.dto;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import it.tesi.nis2.entity.ObligationDocumentStatus;
import it.tesi.nis2.entity.ObligationType;
import it.tesi.nis2.validation.FieldSource;
import it.tesi.nis2.validation.FieldType;
import it.tesi.nis2.validation.FieldViolation;
import it.tesi.nis2.validation.Requirement;

/**
 * Modulo di compilazione guidata di un adempimento: elenco dei campi previsti
 * con obbligatorietà, valore corrente e, se riusato, l'adempimento da cui
 * proviene. Generato dal catalogo dei campi, quindi la UI non duplica regole.
 */
public record DocumentFormResponse(
    UUID documentId,
    UUID incidentId,
    ObligationType obligationType,
    ObligationDocumentStatus status,
    OffsetDateTime dueAt,
    int latestVersionNumber,
    boolean editable,
    List<FormField> fields,
    List<FieldViolation> missingForFinalization
) {

    /**
     * Un campo del modulo guidato: chiave, etichetta, origine, tipo, obbligatorietà, valore già noto
     * e, se riusato, l'adempimento da cui proviene.
     */
    public record FormField(
        String key,
        String label,
        FieldSource source,
        FieldType type,
        Requirement requirement,
        List<String> allowedValues,
        Object value,
        ObligationType reusedFrom
    ) {}
}
