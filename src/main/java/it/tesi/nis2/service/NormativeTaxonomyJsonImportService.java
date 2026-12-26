package it.tesi.nis2.service;

import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import it.tesi.nis2.dto.NormativeTaxonomyImportResponse;
import it.tesi.nis2.entity.NormativeTaxonomyCategory;
import it.tesi.nis2.entity.NormativeTaxonomyEntry;
import it.tesi.nis2.entity.NormativeTaxonomyVersion;
import it.tesi.nis2.repository.NormativeTaxonomyCategoryRepository;
import it.tesi.nis2.repository.NormativeTaxonomyEntryRepository;
import it.tesi.nis2.repository.NormativeTaxonomyVersionRepository;
import it.tesi.nis2.util.Hashing;

/**
 * Caricamento "a dati" delle tassonomie normative.
 *
 * <p>All'avvio vengono letti tutti i file JSON che corrispondono al pattern
 * {@code nis2.taxonomy.official-location}. Per aggiungere una nuova versione
 * della tassonomia basta depositare un nuovo file JSON (con un nuovo
 * {@code taxonomyId}) nella cartella: non serve modificare il codice né, se il
 * pattern punta al file system ({@code file:...}), ricompilare.
 *
 * <p>Ogni versione è identificata dal proprio {@code taxonomyId} ed è immutabile:
 * un file con un {@code taxonomyId} già presente viene ignorato. Ogni file è
 * importato in una transazione separata: un file malformato non compromette
 * gli altri.
 */
@Service
public class NormativeTaxonomyJsonImportService {

    private static final org.slf4j.Logger log =
        org.slf4j.LoggerFactory.getLogger(NormativeTaxonomyJsonImportService.class);

    private final ObjectMapper objectMapper;
    private final NormativeTaxonomyVersionRepository versionRepository;
    private final NormativeTaxonomyCategoryRepository categoryRepository;
    private final NormativeTaxonomyEntryRepository entryRepository;
    private final TransactionTemplate transactionTemplate;
    /**
     * Percorso (pattern) dei file da importare: predefinito dentro il jar, ma configurabile anche
     * su una cartella esterna ({@code file:...}) per aggiornare la tassonomia senza ricompilare.
     */
    private final String location;

    public NormativeTaxonomyJsonImportService(
            ObjectMapper objectMapper,
            NormativeTaxonomyVersionRepository versionRepository,
            NormativeTaxonomyCategoryRepository categoryRepository,
            NormativeTaxonomyEntryRepository entryRepository,
            TransactionTemplate transactionTemplate,
            @Value("${nis2.taxonomy.official-location:classpath*:taxonomies/official/**/*.json}")
            String location) {

        this.objectMapper = objectMapper;
        this.versionRepository = versionRepository;
        this.categoryRepository = categoryRepository;
        this.entryRepository = entryRepository;
        this.transactionTemplate = transactionTemplate;
        this.location = location;
    }

    /**
     * Importa tutti i file trovati nella posizione configurata e restituisce l'esito di ciascuno.
     * Ogni file è importato in una transazione separata: un errore viene riportato nell'esito di
     * quel file senza bloccare gli altri.
     */
    public List<NormativeTaxonomyImportResponse> importAll() {

        Resource[] resources;

        try {
            resources = new PathMatchingResourcePatternResolver().getResources(location);
        } catch (IOException e) {
            throw new IllegalStateException(
                "Impossibile leggere le tassonomie da " + location, e);
        }

        List<NormativeTaxonomyImportResponse> results = new ArrayList<>();

        for (Resource resource : resources) {
            try {
                results.add(transactionTemplate.execute(status -> importResource(resource)));
            } catch (RuntimeException e) {
                results.add(new NormativeTaxonomyImportResponse(
                    resource.getFilename(), 0, 0, false,
                    "ERRORE: " + e.getMessage()));
            }
        }

        return results;
    }

    /**
     * Importa un singolo file: lettura, controlli di struttura, verifica che la versione non sia
     * già presente, salvataggio di versione, categorie e voci con l'impronta SHA-256 del file.
     */
    private NormativeTaxonomyImportResponse importResource(Resource resource) {

        byte[] bytes;

        try (InputStream input = resource.getInputStream()) {
            bytes = input.readAllBytes();
        } catch (IOException e) {
            throw new IllegalStateException("Lettura fallita: " + resource.getFilename(), e);
        }

        JsonNode root = objectMapper.readTree(bytes);
        validate(root, resource.getFilename());

        String taxonomyId = root.path("taxonomyId").asString();

        var existing = versionRepository.findByTaxonomyId(taxonomyId);

        if (existing.isPresent()) {
            // Una versione caricata non viene mai modificata: le classificazioni
            // già registrate si riferiscono alle sue voci. Se il file è cambiato
            // lo si segnala: una nuova versione richiede un nuovo taxonomyId.
            String storedSha = existing.get().getSourceSha256();
            boolean changed = storedSha != null && !storedSha.equals(Hashing.sha256(bytes));
            String message = changed
                ? "ATTENZIONE: il file " + resource.getFilename() + " è diverso da quello "
                    + "importato (SHA-256 non coincidente). La versione caricata resta invariata: "
                    + "per una nuova versione usare un nuovo taxonomyId."
                : "Versione già presente: file ignorato.";
            if (changed) {
                log.warn(message);
            }
            return new NormativeTaxonomyImportResponse(
                taxonomyId,
                (int) categoryRepository.countCategories(taxonomyId),
                (int) entryRepository.countEntries(taxonomyId),
                true,
                message);
        }

        // Nuova versione: si registrano i dati della fonte, compresa la data di acquisizione
        NormativeTaxonomyVersion version = new NormativeTaxonomyVersion();

        version.setTaxonomyId(taxonomyId);
        version.setTitle(root.path("title").asString());
        version.setSourceDocument(root.path("sourceDocument").asString());
        version.setPublication(root.path("publication").asString(null));
        version.setEffectiveDate(LocalDate.parse(root.path("effectiveDate").asString()));
        version.setAnnex(root.path("annex").asString(null));
        version.setSourceUrl(root.path("sourceUrl").asString(null));
        version.setAcquiredAt(LocalDate.parse(root.path("acquiredAt").asString()));
        version.setSourceSha256(Hashing.sha256(bytes));
        version.setImportedAt(OffsetDateTime.now());

        version = versionRepository.save(version);

        int categoriesImported = 0;
        int entriesImported = 0;

        for (JsonNode categoryNode : root.path("categories")) {

            NormativeTaxonomyCategory category = new NormativeTaxonomyCategory();

            category.setTaxonomyVersion(version);
            category.setCategoryCode(categoryNode.path("categoryCode").asString());
            category.setName(categoryNode.path("name").asString());
            category.setSortOrder(categoryNode.path("sortOrder").asInt(categoriesImported + 1));

            category = categoryRepository.save(category);
            categoriesImported++;

            int entryOrder = 1;

            for (JsonNode entryNode : categoryNode.path("entries")) {

                NormativeTaxonomyEntry entry = new NormativeTaxonomyEntry();

                entry.setCategory(category);
                entry.setEntryCode(entryNode.path("entryCode").asString());
                entry.setDescription(entryNode.path("description").asString());
                entry.setSortOrder(entryNode.path("sortOrder").asInt(entryOrder));
                entryOrder++;

                entryRepository.save(entry);
                entriesImported++;
            }
        }

        return new NormativeTaxonomyImportResponse(
            taxonomyId,
            categoriesImported,
            entriesImported,
            false,
            "Importazione completata da " + resource.getFilename());
    }

    /**
     * Controlli strutturali sul file prima di scrivere nel database: campi obbligatori presenti,
     * almeno una categoria, ogni categoria con almeno una voce, nessun codice voce duplicato.
     */
    private static void validate(JsonNode root, String fileName) {

        for (String field : List.of("taxonomyId", "title", "sourceDocument",
                "effectiveDate", "acquiredAt")) {
            if (root.path(field).asString("").isBlank()) {
                throw new IllegalArgumentException(
                    fileName + ": campo obbligatorio mancante '" + field + "'");
            }
        }

        JsonNode categories = root.path("categories");

        if (!categories.isArray() || categories.isEmpty()) {
            throw new IllegalArgumentException(fileName + ": nessuna categoria");
        }

        Set<String> codes = new HashSet<>();

        for (JsonNode category : categories) {

            if (category.path("categoryCode").asString("").isBlank()
                    || category.path("name").asString("").isBlank()) {
                throw new IllegalArgumentException(
                    fileName + ": categoria senza codice o nome");
            }

            JsonNode entries = category.path("entries");

            if (!entries.isArray() || entries.isEmpty()) {
                throw new IllegalArgumentException(
                    fileName + ": categoria senza voci: " + category.path("name").asString());
            }

            for (JsonNode entry : entries) {
                String code = entry.path("entryCode").asString("");
                if (code.isBlank() || entry.path("description").asString("").isBlank()) {
                    throw new IllegalArgumentException(
                        fileName + ": voce senza codice o descrizione");
                }
                if (!codes.add(code)) {
                    throw new IllegalArgumentException(
                        fileName + ": codice voce duplicato " + code);
                }
            }
        }
    }
}
