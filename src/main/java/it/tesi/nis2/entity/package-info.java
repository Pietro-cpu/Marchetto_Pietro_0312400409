/**
 * Modello dei dati: entità JPA corrispondenti alle tabelle create dalle migrazioni Flyway.
 * Le entità annotate {@code @Immutable} (versioni dei documenti, eventi di riclassificazione,
 * tassonomie) non vengono mai modificate dopo l'inserimento; in PostgreSQL il vincolo è
 * rafforzato da trigger.
 */
package it.tesi.nis2.entity;
