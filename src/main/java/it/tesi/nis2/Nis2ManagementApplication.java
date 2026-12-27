package it.tesi.nis2;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Punto di avvio dell'applicazione Spring Boot.
 * <p>
 * All'avvio Spring crea i componenti (controller, service, repository), applica le
 * migrazioni Flyway al database, verifica che le entità JPA corrispondano allo schema
 * e carica le tassonomie presenti in {@code resources/taxonomies}. Il server web
 * incorporato espone le API REST e l'interfaccia web (cartella {@code static}).
 */
@SpringBootApplication
public class Nis2ManagementApplication {

	/**
	 * Avvia il server web incorporato (porta predefinita 8080).
	 */
	public static void main(String[] args) {
		SpringApplication.run(Nis2ManagementApplication.class, args);
	}

}
