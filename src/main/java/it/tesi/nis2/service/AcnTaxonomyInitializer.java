
package it.tesi.nis2.service;

import java.time.LocalDateTime;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class AcnTaxonomyInitializer implements CommandLineRunner {

    private final AcnTaxonomyImportService importService;

    public AcnTaxonomyInitializer(
            AcnTaxonomyImportService importService) {
        this.importService = importService;
    }

    @Override
    public void run(String... args) {

        LocalDateTime acquiredAt =
                LocalDateTime.of(2026, 12, 5, 0, 0);

        String result = importService.importTaxonomy(acquiredAt);

        System.out.println("=== IMPORTAZIONE TASSONOMIA ACN ===");
        System.out.println(result);
    }
}
