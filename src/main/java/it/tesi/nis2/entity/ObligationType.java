package it.tesi.nis2.entity;

/**
 * I tre adempimenti di notifica previsti dall'art. 25 del D.Lgs. 138/2024.
 * <p>
 * L'ordine di dichiarazione è anche l'ordine obbligatorio di trasmissione.
 */
public enum ObligationType {

    /**
     * Pre-notifica: entro 24 ore dalla presa di conoscenza dell'incidente.
     */
    PRE_NOTIFICATION("pre-notifica"),
    /**
     * Notifica: entro 72 ore dalla presa di conoscenza, con valutazione iniziale dell'impatto.
     */
    NOTIFICATION_72H("notifica"),
    /**
     * Relazione finale: entro un mese dalla trasmissione della notifica.
     */
    FINAL_REPORT("relazione finale");

    private final String label;

    ObligationType(String label) {
        this.label = label;
    }

    /** Nome dell'adempimento da mostrare all'operatore. */
    public String label() {
        return label;
    }
}
