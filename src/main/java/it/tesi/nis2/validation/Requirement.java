package it.tesi.nis2.validation;

/** Livello di obbligatorietà di un campo per un determinato adempimento. */
public enum Requirement {

    /** Il documento non può essere finalizzato se il campo è vuoto. */
    REQUIRED("O"),

    /** Il campo può essere compilato ma non è vincolante. */
    OPTIONAL("F"),

    /** Il campo non fa parte dell'adempimento e viene rifiutato se inviato. */
    NOT_APPLICABLE("-");

    private final String symbol;

    Requirement(String symbol) {
        this.symbol = symbol;
    }

    /** Simbolo usato nella matrice: O = obbligatorio, F = facoltativo, - = non previsto. */
    public String getSymbol() {
        return symbol;
    }
}
