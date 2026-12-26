/**
 * Livello di presentazione: controller REST. Ricevono le richieste HTTP dell'interfaccia,
 * validano i dati in ingresso e delegano tutta la logica ai service. Gli errori sono restituiti
 * nel formato standard ProblemDetail (RFC 9457) da {@link it.tesi.nis2.controller.GlobalExceptionHandler}.
 */
package it.tesi.nis2.controller;
