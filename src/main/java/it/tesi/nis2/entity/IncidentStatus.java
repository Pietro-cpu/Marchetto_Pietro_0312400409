package it.tesi.nis2.entity;

/**
 * Stato di gestione dell'incidente.
 */
public enum IncidentStatus {
    /**
     * Appena registrato, flusso di notifica non ancora attivato.
     */
    OPEN,
    /**
     * Flusso di notifica attivo: documenti di adempimento in compilazione o trasmissione.
     */
    UNDER_ASSESSMENT,
    /**
     * Relazione finale trasmessa: l'incidente non è più modificabile.
     */
    CLOSED
}