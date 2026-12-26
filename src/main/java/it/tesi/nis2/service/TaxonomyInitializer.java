package it.tesi.nis2.service;

import java.time.LocalDateTime;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * Popolamento delle tassonomie all'avvio, a partire dai file dati.
 * Disattivabile con {@code nis2.taxonomy.import-on-startup=false}.
 */
@Component
@Order(1)
public class TaxonomyInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(TaxonomyInitializer.class);

    private final AcnTaxonomyImportService mispImportService;
    private final NormativeTaxonomyJsonImportService normativeImportService;
    private final boolean enabled;
    private final LocalDateTime mispAcquiredAt;

    public TaxonomyInitializer(
            AcnTaxonomyImportService mispImportService,
            NormativeTaxonomyJsonImportService normativeImportService,
            @Value("${nis2.taxonomy.import-on-startup:true}") boolean enabled,
            @Value("${nis2.taxonomy.misp-acquired-at:2026-12-05T00:00:00}")
            LocalDateTime mispAcquiredAt) {
        this.mispImportService = mispImportService;
        this.normativeImportService = normativeImportService;
        this.enabled = enabled;
        this.mispAcquiredAt = mispAcquiredAt;
    }

    /**
     * Eseguito da Spring Boot subito dopo l'avvio: importa la Tassonomia Cyber ACN e tutte le
     * tassonomie normative presenti, registrando nel log l'esito di ciascun file.
     */
    @Override
    public void run(String... args) {

        if (!enabled) {
            return;
        }

        log.info("Tassonomia ACN (MISP): {}", mispImportService.importTaxonomy(mispAcquiredAt));

        normativeImportService.importAll().forEach(result -> log.info(
            "Tassonomia {}: {} categorie, {} voci - {}",
            result.taxonomyId(), result.categoriesImported(),
            result.entriesImported(), result.message()));
    }
}
