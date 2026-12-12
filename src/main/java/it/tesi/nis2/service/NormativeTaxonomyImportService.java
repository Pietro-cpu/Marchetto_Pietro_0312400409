
package it.tesi.nis2.service;

import java.io.InputStream;
import java.time.LocalDate;

import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import it.tesi.nis2.dto.NormativeTaxonomyImportResponse;
import it.tesi.nis2.entity.NormativeTaxonomyVersion;
import it.tesi.nis2.entity.NormativeTaxonomyCategory;
import it.tesi.nis2.entity.NormativeTaxonomyEntry;
import it.tesi.nis2.repository.NormativeTaxonomyVersionRepository;
import it.tesi.nis2.repository.NormativeTaxonomyCategoryRepository;
import it.tesi.nis2.repository.NormativeTaxonomyEntryRepository;

@Service
public class NormativeTaxonomyImportService {

    private static final String RESOURCE_PATH =
        "taxonomies/official/dpcm-111/dpcm-111-2025.json";

    private final ObjectMapper objectMapper;
    private final NormativeTaxonomyVersionRepository versionRepository;
    private final NormativeTaxonomyCategoryRepository categoryRepository;
    private final NormativeTaxonomyEntryRepository entryRepository;

    public NormativeTaxonomyImportService(
            ObjectMapper objectMapper,
            NormativeTaxonomyVersionRepository versionRepository,
            NormativeTaxonomyCategoryRepository categoryRepository,
            NormativeTaxonomyEntryRepository entryRepository) {

        this.objectMapper = objectMapper;
        this.versionRepository = versionRepository;
        this.categoryRepository = categoryRepository;
        this.entryRepository = entryRepository;
    }

    @Transactional
    public NormativeTaxonomyImportResponse importDpcm111() {

        try (InputStream input = new ClassPathResource(RESOURCE_PATH)
                .getInputStream()) {

            JsonNode root = objectMapper.readTree(input);

            String taxonomyId = root.path("taxonomyId").asText();

            if (taxonomyId.isBlank()) {
                throw new IllegalArgumentException(
                    "taxonomyId mancante nel JSON");
            }

            // Evita di importare due volte la stessa tassonomia
            var existing = versionRepository.findByTaxonomyId(taxonomyId);

            if (existing.isPresent()) {
                int categoryCount = 0;
                int entryCount = 0;

                var categories =
                    categoryRepository
                        .findByTaxonomyVersion_IdOrderBySortOrder(
                            existing.get().getId());

                categoryCount = categories.size();

                for (NormativeTaxonomyCategory category : categories) {
                    entryCount += entryRepository
                        .findByCategory_IdOrderBySortOrder(
                            category.getId()).size();
                }

                return new NormativeTaxonomyImportResponse(
                    taxonomyId,
                    categoryCount,
                    entryCount,
                    true,
                    "Tassonomia già presente nel database."
                );
            }

            JsonNode source = root.path("source");

            NormativeTaxonomyVersion version =
                new NormativeTaxonomyVersion();

            version.setTaxonomyId(taxonomyId);
            version.setTitle(root.path("title").asText());
            version.setSourceDocument(
                source.path("document").asText());
            version.setPublication(
                source.path("publication").asText());
            version.setAnnex(
                source.path("annex").asText());
            version.setSourceUrl(
                source.path("sourceUrl").asText());

            if (!source.path("effectiveDate").isMissingNode()) {
                version.setEffectiveDate(
                    LocalDate.parse(source.path("effectiveDate").asText()));
            }

            if (!source.path("acquiredAt").isMissingNode()) {
                version.setAcquiredAt(
                    LocalDate.parse(source.path("acquiredAt").asText()));
            }

            version = versionRepository.save(version);

            JsonNode categories = root.path("categories");

            if (!categories.isArray() || categories.isEmpty()) {
                throw new IllegalArgumentException(
                    "Il JSON non contiene categorie valide.");
            }

            int categoriesImported = 0;
            int entriesImported = 0;

            for (JsonNode categoryNode : categories) {

                NormativeTaxonomyCategory category =
                    new NormativeTaxonomyCategory();

                category.setTaxonomyVersion(version);
                category.setCategoryCode(
                    categoryNode.path("categoryCode").asText());
                category.setName(
                    categoryNode.path("name").asText());
                category.setSortOrder(categoriesImported + 1);

                category = categoryRepository.save(category);
                categoriesImported++;

                JsonNode entries = categoryNode.path("entries");

                if (!entries.isArray() || entries.isEmpty()) {
                    throw new IllegalArgumentException(
                        "Categoria senza voci: " + category.getName());
                }

                int entryOrder = 1;

                for (JsonNode entryNode : entries) {

                    NormativeTaxonomyEntry entry =
                        new NormativeTaxonomyEntry();

                    entry.setCategory(category);
                    entry.setEntryCode(
                        entryNode.path("code").asText());
                    entry.setDescription(
                        entryNode.path("description").asText());
                    entry.setSortOrder(entryOrder++);

                    entryRepository.save(entry);
                    entriesImported++;
                }
            }

            return new NormativeTaxonomyImportResponse(
                taxonomyId,
                categoriesImported,
                entriesImported,
                false,
                "Importazione normativa completata."
            );

        } catch (Exception e) {
            throw new IllegalStateException(
                "Errore durante l'importazione della tassonomia normativa: "
                    + e.getMessage(),
                e
            );
        }
    }
}
