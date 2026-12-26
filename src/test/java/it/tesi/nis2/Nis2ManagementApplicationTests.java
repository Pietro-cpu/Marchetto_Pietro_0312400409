package it.tesi.nis2;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * Verifica di base: il contesto Spring si avvia (configurazione, migrazioni Flyway sul database
 * H2 di test, validazione dello schema JPA e caricamento delle tassonomie).
 */
@SpringBootTest
class Nis2ManagementApplicationTests {

	@Test
	void contextLoads() {
	}

}
