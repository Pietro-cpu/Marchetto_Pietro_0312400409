
package it.tesi.nis2.service;

import java.io.InputStream;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.springframework.core.io.ClassPathResource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import it.tesi.nis2.dto.NormativeTaxonomyImportResponse;
import it.tesi.nis2.entity.NormativeTaxonomyCategory;
import it.tesi.nis2.entity.NormativeTaxonomyEntry;
import it.tesi.nis2.entity.NormativeTaxonomyVersion;
import it.tesi.nis2.repository.NormativeTaxonomyCategoryRepository;
import it.tesi.nis2.repository.NormativeTaxonomyEntryRepository;
import it.tesi.nis2.repository.NormativeTaxonomyVersionRepository;

@Service
public class NormativeTaxonomyJsonImportService {

    private static final Map<String, String> RESOURCES = Map.of(
        "nis-important-379907-2025",
        "taxonomies/official/nis/nis-important-379907-2025.json",

        "nis-essential-379907-2025",
        "taxonomies/official/nis/nis-essential-379907-2025.json",

        "law-90-2024-2026",
        "taxonomies/official/nis/law-90-2024-2026.json"
    );

    private final ObjectMapper objectMapper;
    private final NormativeTaxonomyVersionRepository versionRepository;
    private final NormativeTaxonomyCategoryRepository categoryRepository;
    private final NormativeTaxonomyEntryRepository entryRepository;

    public NormativeTaxonomyJsonImportService(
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
    public NormativeTaxonomyImportResponse importTaxonomy(String key) {

        String resourcePath = RESOURCES.get(key);

        if (resourcePath == null) {
            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Chiave tassonomia non riconosciuta: " + key
            );
        }

        try (InputStream input = new ClassPathResource(resourcePath)
                .getInputStream()) {

            JsonNode root = objectMapper.readTree(input);

            String taxonomyId = root.path("taxonomyId").asText();

            var existing = versionRepository.findByTaxonomyId(taxonomyId);

            if (existing.isPresent()) {
                List<NormativeTaxonomyCategory> categories =
                    categoryRepository
                        .findByTaxonomyVersion_IdOrderBySortOrder(
                            existing.get().getId()
                        );

                int entriesCount = categories.stream()
                    .mapToInt(category ->
                        entryRepository
                            .findByCategory_IdOrderBySortOrder(
                                category.getId()
                            ).size()
                    )
                    .sum();

                return new NormativeTaxonomyImportResponse(
                    taxonomyId,
                    categories.size(),
                    entriesCount,
                    true,
                    "Tassonomia già presente nel database."
                );
            }

            NormativeTaxonomyVersion version =
                new NormativeTaxonomyVersion();

            version.setTaxonomyId(taxonomyId);
            version.setTitle(root.path("title").asText());
            version.setSourceDocument(
                root.path("sourceDocument").asText()
            );
            version.setPublication(
                root.path("publication").asText()
            );
            version.setEffectiveDate(
                LocalDate.parse(root.path("effectiveDate").asText())
            );
            version.setAnnex(root.path("annex").asText());
            version.setSourceUrl(root.path("sourceUrl").asText());
            version.setAcquiredAt(
                LocalDate.parse(root.path("acquiredAt").asText())
            );

            version = versionRepository.save(version);

            int categoriesImported = 0;
            int entriesImported = 0;

            for (JsonNode categoryNode : root.path("categories")) {

                NormativeTaxonomyCategory category =
                    new NormativeTaxonomyCategory();

                category.setTaxonomyVersion(version);
                category.setCategoryCode(
                    categoryNode.path("categoryCode").asText()
                );
                category.setName(
                    categoryNode.path("name").asText()
                );
                category.setSortOrder(
                    categoryNode.path("sortOrder").asInt()
                );

                category = categoryRepository.save(category);
                categoriesImported++;

                for (JsonNode entryNode : categoryNode.path("entries")) {

                    NormativeTaxonomyEntry entry =
                        new NormativeTaxonomyEntry();

                    entry.setCategory(category);
                    entry.setEntryCode(
                        entryNode.path("entryCode").asText()
                    );
                    entry.setDescription(
                        entryNode.path("description").asText()
                    );
                    entry.setSortOrder(
                        entryNode.path("sortOrder").asInt()
                    );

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
                "Errore durante l'importazione della tassonomia: "
                    + e.getMessage(),
                e
            );
        }
    }
}
