
package it.tesi.nis2.service;

import java.io.InputStream;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.fasterxml.jackson.databind.ObjectMapper;

import it.tesi.nis2.dto.AcnTaxonomyFile;
import it.tesi.nis2.entity.TaxonomyEntry;
import it.tesi.nis2.entity.TaxonomyPredicate;
import it.tesi.nis2.entity.TaxonomyVersion;
import it.tesi.nis2.repository.TaxonomyEntryRepository;
import it.tesi.nis2.repository.TaxonomyPredicateRepository;
import it.tesi.nis2.repository.TaxonomyVersionRepository;

@Service
public class AcnTaxonomyImportService {

    private static final String RESOURCE_PATH =
            "taxonomies/misp/acn-machinetag.json";

    private static final String SOURCE_URL =
            "https://github.com/MISP/misp-taxonomies/blob/main/acn/machinetag.json";

    private final ObjectMapper objectMapper;
    private final TaxonomyVersionRepository versionRepository;
    private final TaxonomyPredicateRepository predicateRepository;
    private final TaxonomyEntryRepository entryRepository;

    public AcnTaxonomyImportService(
            ObjectMapper objectMapper,
            TaxonomyVersionRepository versionRepository,
            TaxonomyPredicateRepository predicateRepository,
            TaxonomyEntryRepository entryRepository) {

        this.objectMapper = objectMapper;
        this.versionRepository = versionRepository;
        this.predicateRepository = predicateRepository;
        this.entryRepository = entryRepository;
    }

    @Transactional
    public String importTaxonomy(LocalDateTime acquiredAt) {

        try {
            ClassPathResource resource =
                    new ClassPathResource(RESOURCE_PATH);

            byte[] jsonBytes;

            try (InputStream inputStream = resource.getInputStream()) {
                jsonBytes = inputStream.readAllBytes();
            }

            AcnTaxonomyFile taxonomy =
                    objectMapper.readValue(jsonBytes, AcnTaxonomyFile.class);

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
