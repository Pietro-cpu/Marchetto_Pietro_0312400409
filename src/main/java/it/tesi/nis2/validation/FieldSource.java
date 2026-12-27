package it.tesi.nis2.validation;

/**
 * Origine del valore di un campo di un documento di adempimento.
 * Determina chi lo compila e da dove viene riusato.
 */
public enum FieldSource {

    /** Ricavato automaticamente dalla scheda dell'incidente (riuso dati). */
    INCIDENT("Scheda incidente"),

    /** Ricavato dalla classificazione corrente secondo la tassonomia. */
    CLASSIFICATION("Classificazione"),

    /** Inserito dall'operatore nel modulo dell'adempimento. */
    OPERATOR("Operatore");

    private final String label;

    FieldSource(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
