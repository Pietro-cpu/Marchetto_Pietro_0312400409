package it.tesi.nis2.validation;

import java.util.List;

import it.tesi.nis2.entity.ObligationType;

/**
 * Matrice campo/adempimento generata dal catalogo {@link ObligationField}.
 *
 * <p>Non è redatta a mano: la versione inclusa nella relazione
 * ({@code docs/matrice-campi-obbligatori.md}) è prodotta da
 * {@link #toMarkdown()} e un test automatico verifica che coincida.
 */
public final class RequiredFieldMatrix {

    /**
     * Classe di sole funzioni statiche: non va istanziata.
     */
    private RequiredFieldMatrix() {
    }

    /**
     * Una riga della matrice: il campo e la sua obbligatorietà nei tre adempimenti.
     */
    public record Row(
        String field,
        String label,
        FieldSource source,
        FieldType type,
        Requirement preNotification,
        Requirement notification72h,
        Requirement finalReport
    ) {}

    /**
     * Righe della matrice, calcolate dal catalogo {@link ObligationField}.
     */
    public static List<Row> rows() {
        return List.of(ObligationField.values()).stream()
            .map(f -> new Row(
                f.getKey(),
                f.getLabel(),
                f.getSource(),
                f.getType(),
                f.requirementFor(ObligationType.PRE_NOTIFICATION),
                f.requirementFor(ObligationType.NOTIFICATION_72H),
                f.requirementFor(ObligationType.FINAL_REPORT)))
            .toList();
    }

    /**
     * Matrice in formato Markdown, come pubblicata in {@code docs/matrice-campi-obbligatori.md}.
     */
    public static String toMarkdown() {

        StringBuilder md = new StringBuilder();

        md.append("# Matrice dei campi obbligatori per adempimento\n\n");
        md.append("> File generato da `RequiredFieldMatrix.toMarkdown()`: non modificare a mano.\n");
        md.append("> Rigenerare con `mvn test -Dmatrix.update=true`.\n\n");
        md.append("Legenda: **O** = obbligatorio, **F** = facoltativo, **-** = non previsto.\n\n");
        md.append("| Campo | Descrizione | Origine | Tipo | Pre-notifica (24h) | Notifica (72h) | Relazione finale (1 mese) |\n");
        md.append("|---|---|---|---|:-:|:-:|:-:|\n");

        for (Row row : rows()) {
            md.append("| `").append(row.field()).append("` | ")
              .append(row.label()).append(" | ")
              .append(row.source().getLabel()).append(" | ")
              .append(row.type()).append(" | ")
              .append(row.preNotification().getSymbol()).append(" | ")
              .append(row.notification72h().getSymbol()).append(" | ")
              .append(row.finalReport().getSymbol()).append(" |\n");
        }

        md.append("\n");

        for (ObligationType type : ObligationType.values()) {
            long required = rows().stream()
                .filter(r -> ObligationField.byKey(r.field()).orElseThrow()
                    .requirementFor(type) == Requirement.REQUIRED)
                .count();
            md.append("- ").append(type).append(": ")
              .append(required).append(" campi obbligatori\n");
        }

        return md.toString();
    }
}
