package it.tesi.nis2.entity;

/**
 * Stato di un documento di adempimento. Le transizioni ammesse sono solo in avanti:
 * DRAFT → FINALIZED → TRANSMITTED.
 */
public enum ObligationDocumentStatus {
    /**
     * Bozza: salvabile più volte, ogni salvataggio crea una nuova versione.
     */
    DRAFT,
    /**
     * Finalizzato: tutti i campi obbligatori sono presenti, la versione da inviare è congelata.
     */
    FINALIZED,
    /**
     * Trasmesso al CSIRT Italia (trasmissione simulata): non più modificabile.
     */
    TRANSMITTED
}