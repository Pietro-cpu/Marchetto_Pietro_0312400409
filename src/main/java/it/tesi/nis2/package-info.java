/**
 * Applicazione per la gestione delle notifiche di incidente significativo al CSIRT Italia
 * (D.Lgs. 138/2024, recepimento della direttiva NIS2), applicata a un'Azienda sanitaria.
 *
 * <p>Organizzazione a livelli:
 * <ul>
 *   <li>{@code controller}: API REST usate dallinterfaccia web;</li>
 *   <li>{@code service}: regole applicative (significatività, scadenze, versioni, trasmissioni);</li>
 *   <li>{@code validation}: catalogo dei campi di ogni adempimento e loro validazione;</li>
 *   <li>{@code repository}: accesso al database con Spring Data JPA;</li>
 *   <li>{@code entity}: tabelle del database mappate come oggetti Java;</li>
 *   <li>{@code dto}: oggetti scambiati in ingresso e in uscita dalle API;</li>
 *   <li>{@code config} e {@code util}: configurazione e funzioni di supporto.</li>
 * </ul>
 */
package it.tesi.nis2;
