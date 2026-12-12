package it.tesi.nis2.api;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;

import tools.jackson.databind.JsonNode;

import it.tesi.nis2.entity.AffectedService;

/**
 * Le categorie e sottocategorie caricate coincidono con l'output della query
 * di conteggio e con i file sorgente allegati.
 */
@DisplayName("Caricamento delle tassonomie e query di conteggio")
class TaxonomyLoadingTest extends ApiTestSupport {

    @ParameterizedTest(name = "{0}: {1} categorie, {2} voci")
    @CsvSource({
        "NIS-ESSENZIALI-2025, 1, 4",
        "NIS-IMPORTANTI-2025, 1, 3",
        "LEGGE-90-2024-2026,  1, 3",
        "DPCM-111-2025-ICP,   5, 20",
    })
    @DisplayName("Conteggi della query = valori dichiarati = file sorgente")
    void countsMatchSourceFiles(String taxonomyId, long categories, long entries) throws Exception {

        JsonNode counts = get("/api/normative-taxonomies/" + taxonomyId + "/counts");

        assertThat(counts.path("categoriesCount").asLong()).isEqualTo(categories);
        assertThat(counts.path("entriesCount").asLong()).isEqualTo(entries);
        assertThat(counts.path("acquiredAt").asString()).isNotBlank();
        assertThat(counts.path("sourceSha256").asString()).hasSize(64);

        // Conteggio indipendente sul file sorgente
        JsonNode file = sourceFile(taxonomyId);
        long fileEntries = file.path("categories").valueStream()
            .mapToLong(c -> c.path("entries").size()).sum();

        assertThat((long) file.path("categories").size()).isEqualTo(categories);
        assertThat(fileEntries).isEqualTo(entries);
    }

    @Test
    @DisplayName("Tassonomia ACN (MISP): 21 predicati e 219 voci")
    void mispCountsMatch() throws Exception {

        JsonNode version = get("/api/taxonomy/versions").get(0);
        JsonNode counts = get("/api/taxonomy/versions/" + version.path("id").asString() + "/counts");

        assertThat(counts.path("predicatesCount").asLong()).isEqualTo(21);
        assertThat(counts.path("entriesCount").asLong()).isEqualTo(219);
    }

    @Test
    @DisplayName("Il ricaricamento non duplica le versioni già presenti")
    void reloadIsIdempotent() throws Exception {

        JsonNode results = post("/api/normative-taxonomies/reload", 200);

        results.forEach(r -> assertThat(r.path("alreadyImported").asBoolean()).isTrue());
        assertThat(get("/api/normative-taxonomies/NIS-ESSENZIALI-2025/counts")
            .path("entriesCount").asLong()).isEqualTo(4);
    }

    @Test
    @DisplayName("La classificazione è vincolata alle voci della tassonomia")
    void classificationIsConstrainedToTaxonomy() throws Exception {

        UUID incidentId = createIncident(AffectedService.CUP, 90, 0);

        postJson("/api/incidents/" + incidentId + "/classification",
            Map.of("taxonomyId", TAXONOMY, "entryCode", "IS-99"), 422);
        postJson("/api/incidents/" + incidentId + "/classification",
            Map.of("taxonomyId", "INESISTENTE", "entryCode", "IS-1"), 422);

        JsonNode classification = postJson("/api/incidents/" + incidentId + "/classification",
            Map.of("taxonomyId", TAXONOMY, "entryCode", "IS-3"), 201);

        // La descrizione è copiata dalla tassonomia, non digitata dall'operatore
        assertThat(classification.path("description").asString())
            .startsWith("Il soggetto NIS ha evidenza della violazione dei livelli di servizio");
    }

    private JsonNode sourceFile(String taxonomyId) throws Exception {
        for (var resource : new PathMatchingResourcePatternResolver()
                .getResources("classpath*:taxonomies/official/**/*.json")) {
            JsonNode node = json.readTree(resource.getInputStream().readAllBytes());
            if (node.path("taxonomyId").asString().equals(taxonomyId)) {
                return node;
            }
        }
        throw new AssertionError("File sorgente non trovato per " + taxonomyId);
    }
}
