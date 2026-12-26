package it.tesi.nis2.api;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import tools.jackson.databind.JsonNode;

import it.tesi.nis2.entity.AffectedService;
import it.tesi.nis2.entity.ObligationType;

/**
 * Caratterizzazione facoltativa con la Tassonomia Cyber ACN: catalogo completo,
 * attributi associati all'incidente e riportati nei campi facoltativi dei documenti.
 */
@DisplayName("Caratterizzazione facoltativa con la Tassonomia Cyber ACN")
class CyberTagTest extends ApiTestSupport {

    private UUID entryId(JsonNode catalog, String predicate, String value) {
        return catalog.path("predicates").valueStream()
            .filter(p -> p.path("value").asString().equals(predicate))
            .flatMap(p -> p.path("entries").valueStream())
            .filter(e -> e.path("value").asString().equals(value))
            .map(e -> UUID.fromString(e.path("id").asString()))
            .findFirst().orElseThrow(() -> new AssertionError(predicate + "=" + value));
    }

    @Test
    @DisplayName("Il catalogo espone i 21 predicati e i 219 valori della TC-ACN")
    void catalogIsComplete() throws Exception {

        JsonNode catalog = get("/api/taxonomy/catalog");

        assertThat(catalog.path("namespace").asString()).isEqualTo("acn");
        assertThat(catalog.path("predicates").size()).isEqualTo(21);
        assertThat(catalog.path("predicates").valueStream()
            .mapToInt(p -> p.path("entries").size()).sum()).isEqualTo(219);
    }

    @Test
    @DisplayName("Gli attributi scelti finiscono, come machinetag, nel campo facoltativo della notifica")
    void tagsAreReusedInDocuments() throws Exception {

        JsonNode catalog = get("/api/taxonomy/catalog");
        JsonNode firstPredicate = catalog.path("predicates").get(0);
        UUID first = UUID.fromString(firstPredicate.path("entries").get(0).path("id").asString());
        String expectedTag = "acn:" + firstPredicate.path("value").asString()
            + "=\"" + firstPredicate.path("entries").get(0).path("value").asString() + "\"";

        UUID incidentId = createIncident(AffectedService.SISTEMI_CLINICI, 45, 400);
        UUID notification = activateFlow(incidentId).get(ObligationType.NOTIFICATION_72H);

        // Facoltativo: senza attributi il campo è vuoto e non blocca nulla
        JsonNode before = get("/api/obligation-documents/" + notification + "/form");
        assertThat(field(before, "cyberTags").path("requirement").asString()).isEqualTo("OPTIONAL");

        JsonNode saved = putJson("/api/incidents/" + incidentId + "/cyber-tags",
            Map.of("entryIds", List.of(first)), 200);
        assertThat(saved.get(0).path("machineTag").asString()).isEqualTo(expectedTag);

        JsonNode after = get("/api/obligation-documents/" + notification + "/form");
        assertThat(field(after, "cyberTags").path("value").asString()).isEqualTo(expectedTag);

        // Sostituzione con insieme vuoto: attributi rimossi
        putJson("/api/incidents/" + incidentId + "/cyber-tags", Map.of("entryIds", List.of()), 200);
        assertThat(get("/api/incidents/" + incidentId + "/cyber-tags").size()).isZero();
    }

    @Test
    @DisplayName("Un valore che non appartiene alla tassonomia è rifiutato")
    void unknownEntryIsRejected() throws Exception {
        UUID incidentId = createIncident(AffectedService.CUP, 10, 10);
        putJson("/api/incidents/" + incidentId + "/cyber-tags",
            Map.of("entryIds", List.of(UUID.randomUUID())), 422);
    }

    private static JsonNode field(JsonNode form, String key) {
        return form.path("fields").valueStream()
            .filter(f -> f.path("key").asString().equals(key))
            .findFirst().orElseThrow();
    }
}
