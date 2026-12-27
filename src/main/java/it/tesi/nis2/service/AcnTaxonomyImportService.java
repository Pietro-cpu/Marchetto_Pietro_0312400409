
package it.tesi.nis2.service;

import java.io.InputStream;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import tools.jackson.databind.ObjectMapper;

import it.tesi.nis2.dto.AcnTaxonomyFile;
import it.tesi.nis2.entity.TaxonomyEntry;
import it.tesi.nis2.entity.TaxonomyPredicate;
import it.tesi.nis2.entity.TaxonomyVersion;
import it.tesi.nis2.repository.TaxonomyEntryRepository;
import it.tesi.nis2.repository.TaxonomyPredicateRepository;
import it.tesi.nis2.repository.TaxonomyVersionRepository;

/**
 * Importazione della Tassonomia Cyber ACN dal file {@code machinetag.json} in formato MISP.
 * <p>
 * Il file è letto da una posizione configurabile ({@code nis2.taxonomy.misp-location}); i
 * predicati e i loro valori sono salvati nelle tabelle {@code taxonomy_predicates} e
 * {@code taxonomy_entries}. Una versione già importata (stesso namespace e numero di
 * versione) non viene importata di nuovo. Del file si conserva l'impronta SHA-256.
 */
@Service
public class AcnTaxonomyImportService {


    /**
     * Indirizzo ufficiale del file sorgente, indicato nella guida ACN alla tassonomia.
     */
    private static final String SOURCE_URL =
            "https://github.com/MISP/misp-taxonomies/blob/main/acn/machinetag.json";

    private final ObjectMapper objectMapper;
    private final TaxonomyVersionRepository versionRepository;
    private final TaxonomyPredicateRepository predicateRepository;
    private final TaxonomyEntryRepository entryRepository;
    private final Resource source;

    public AcnTaxonomyImportService(
            ObjectMapper objectMapper,
            TaxonomyVersionRepository versionRepository,
            TaxonomyPredicateRepository predicateRepository,
            TaxonomyEntryRepository entryRepository,
            @Value("${nis2.taxonomy.misp-location:classpath:taxonomies/misp/acn-machinetag.json}")
            Resource source) {

        this.source = source;

        this.objectMapper = objectMapper;
        this.versionRepository = versionRepository;
        this.predicateRepository = predicateRepository;
        this.entryRepository = entryRepository;
    }

    /**
     * Importa il file nella transazione corrente e restituisce un messaggio con l'esito.
     * Se il file è malformato l'intera importazione è annullata (nessun dato parziale).
     */
    @Transactional
    public String importTaxonomy(LocalDateTime acquiredAt) {

        try {
            Resource resource = source;

            byte[] jsonBytes;

            try (InputStream inputStream = resource.getInputStream()) {
                jsonBytes = inputStream.readAllBytes();
            }

            AcnTaxonomyFile taxonomy =
                    objectMapper.readValue(jsonBytes, AcnTaxonomyFile.class);

            // Controlli di struttura prima di scrivere qualsiasi riga nel database
            validateTaxonomy(taxonomy);

            if (versionRepository
                    .findByNamespaceAndSourceVersion(
                            taxonomy.namespace(), taxonomy.version())
                    .isPresent()) {

                return "Questa versione della tassonomia è già presente.";
            }

            TaxonomyVersion version = new TaxonomyVersion();

            version.setNamespace(taxonomy.namespace());
            version.setDescription(taxonomy.description());
            version.setSourceVersion(taxonomy.version());
            version.setSourceUrl(SOURCE_URL);
            version.setAcquiredAt(acquiredAt);
            version.setImportedAt(LocalDateTime.now());
            version.setChecksum(calculateSha256(jsonBytes));

            version = versionRepository.save(version);

            // Prima i predicati, poi i valori: i valori del file sono raggruppati per nome del predicato
            Map<String, TaxonomyPredicate> predicates = new HashMap<>();

            for (AcnTaxonomyFile.PredicateGroup item
                    : taxonomy.predicates()) {

                TaxonomyPredicate predicate = new TaxonomyPredicate();

                predicate.setTaxonomyVersion(version);
                predicate.setValue(item.value());
                predicate.setExpanded(item.expanded());
                predicate.setExternalUuid(item.uuid());

                predicate = predicateRepository.save(predicate);

                predicates.put(item.value(), predicate);
            }

            int importedEntries = 0;

            for (AcnTaxonomyFile.ValueGroup group : taxonomy.values()) {

                TaxonomyPredicate predicate =
                        predicates.get(group.predicate());

                if (predicate == null) {
                    throw new IllegalArgumentException(
                            "Predicato non trovato: " + group.predicate());
                }

                for (AcnTaxonomyFile.Entry item : group.entry()) {

                    TaxonomyEntry entry = new TaxonomyEntry();

                    entry.setPredicate(predicate);
                    entry.setValue(item.value());
                    entry.setExpanded(item.expanded());
                    entry.setDescription(item.description());
                    entry.setColour(item.colour());
                    entry.setExternalUuid(item.uuid());

                    entryRepository.save(entry);

                    importedEntries++;
                }
            }

            return "Importazione completata. Predicati: "
                    + predicates.size()
                    + ", voci: " + importedEntries;

        } catch (Exception exception) {

            throw new IllegalStateException(
                    "Errore durante l'importazione della tassonomia ACN",
                    exception);
        }
    }

    /**
     * Verifica che il file abbia tutti i campi necessari a predicati e valori.
     */
    private void validateTaxonomy(AcnTaxonomyFile taxonomy) {

        if (taxonomy == null
                || taxonomy.namespace() == null
                || taxonomy.description() == null
                || taxonomy.version() == null
                || taxonomy.predicates() == null
                || taxonomy.values() == null) {

            throw new IllegalArgumentException(
                    "Struttura della tassonomia incompleta.");
        }

        for (AcnTaxonomyFile.PredicateGroup predicate
                : taxonomy.predicates()) {

            if (predicate.value() == null
                    || predicate.expanded() == null
                    || predicate.uuid() == null) {

                throw new IllegalArgumentException(
                        "Predicato con campi mancanti.");
            }
        }

        for (AcnTaxonomyFile.ValueGroup group : taxonomy.values()) {

            if (group.predicate() == null || group.entry() == null) {
                throw new IllegalArgumentException(
                        "Gruppo di valori non valido.");
            }

            for (AcnTaxonomyFile.Entry entry : group.entry()) {

                if (entry.value() == null
                        || entry.expanded() == null
                        || entry.uuid() == null) {

                    throw new IllegalArgumentException(
                            "Voce della tassonomia con campi mancanti.");
                }
            }
        }
    }

    /**
     * Impronta SHA-256 del file importato, in esadecimale.
     */
    private String calculateSha256(byte[] content) throws Exception {

        MessageDigest digest = MessageDigest.getInstance("SHA-256");

        byte[] hash = digest.digest(content);

        StringBuilder result = new StringBuilder();

        for (byte value : hash) {
            result.append(String.format("%02x", value));
        }

        return result.toString();
    }
}
