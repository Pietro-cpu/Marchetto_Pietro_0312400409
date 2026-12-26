package it.tesi.nis2.entity;

public enum ObligationType {

    PRE_NOTIFICATION("pre-notifica"),
    NOTIFICATION_72H("notifica"),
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
