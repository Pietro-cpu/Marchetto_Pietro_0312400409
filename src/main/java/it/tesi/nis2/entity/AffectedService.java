package it.tesi.nis2.entity;

/**
 * Servizi critici dell'azienda sanitaria considerati dal progetto.
 * <p>
 * Il valore è salvato come testo nella colonna {@code affected_service} di incidenti e
 * regole di significatività; ogni servizio ha una propria regola con le soglie.
 */
public enum AffectedService {
    /**
     * Centro Unico di Prenotazione: prenotazione, modifica e disdetta delle prestazioni.
     */
    CUP,
    /**
     * Cartella clinica elettronica (CCE) e applicativi clinico-diagnostici.
     */
    SISTEMI_CLINICI,
    /**
     * Laboratorio analisi: sistema informativo di laboratorio (LIS) per richieste, campioni e referti.
     */
    LABORATORIO
}