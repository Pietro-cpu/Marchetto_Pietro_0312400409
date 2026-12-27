package it.tesi.nis2.entity;

/**
 * Esito del confronto fra una voce della tassonomia ufficiale e il modello adottato
 * (colonna della tabella delle discrepanze).
 */
public enum MappingStatus {
    /**
     * La voce si mappa direttamente sul modello, senza adattamenti.
     */
    DIRECT,
    /**
     * La voce è rappresentata con un adattamento, descritto e motivato.
     */
    PARTIAL,
    /**
     * La voce non è rappresentata nel modello (motivazione obbligatoria).
     */
    NOT_MAPPED
}