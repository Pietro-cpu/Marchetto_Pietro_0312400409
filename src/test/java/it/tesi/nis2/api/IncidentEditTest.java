package it.tesi.nis2.api;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import tools.jackson.databind.JsonNode;

import it.tesi.nis2.entity.AffectedService;
import it.tesi.nis2.entity.ObligationType;

/**
 * Modifica dei dati dell'incidente: ogni cambiamento è tracciato nello storico,
 * dopo la prima trasmissione serve una motivazione, la presa di conoscenza è
 * bloccata e i documenti trasmessi restano immutati.
 */
@DisplayName("Modifica tracciata dei dati dell'incidente")
class IncidentEditTest extends ApiTestSupport {

    private static final String DIFFERENT = "Correzione: conteggio aggiornato dal SOC";

    private JsonNode changes(UUID id) throws Exception {
        return get("/api/incidents/" + id + "/changes");
    }

    private static JsonNode document(JsonNode docs, ObligationType type) {
        return docs.valueStream()
            .filter(d -> d.path("obligationType").asString().equals(type.name()))
            .findFirst().orElseThrow();
    }

    private void transmitPreNotification(UUID documentId) throws Exception {
        Map<String, Object> pre = new LinkedHashMap<>();
        pre.put("contactName", "Responsabile SOC - Mario Rossi");
        pre.put("contactEmail", "soc@asl-esempio.it");
        pre.put("summary", "Indisponibilità del laboratorio analisi.");
        pre.put("suspectedMalicious", false);
        pre.put("crossBorderImpact", false);
        saveDraft(documentId, pre, 200);
        post("/api/obligation-documents/" + documentId + "/finalize", 200);
        post("/api/obligation-documents/" + documentId + "/transmit", 200);
    }

    @Test
    @DisplayName("Prima della trasmissione: modifica libera, storico per campo, significatività da rivalutare")
    void editBeforeTransmissionIsTracked() throws Exception {

        Map<String, Object> body = incidentBody(AffectedService.LABORATORIO, 90, 500, false);
        UUID id = createIncident(body);
        post("/api/incidents/" + id + "/evaluate-significance", 200);

        body.put("title", "Fermo del LIS (titolo corretto)");
        body.put("affectedUsers", 600);
        JsonNode updated = putJson("/api/incidents/" + id, body, 200);

        assertThat(updated.path("title").asString()).isEqualTo("Fermo del LIS (titolo corretto)");
        assertThat(updated.path("significant").isNull()).isTrue();

        JsonNode history = changes(id);
        List<String> fields = history.valueStream().map(c -> c.path("field").asString()).toList();
        assertThat(fields).containsExactlyInAnyOrder("title", "affectedUsers");

        JsonNode users = history.valueStream()
            .filter(c -> c.path("field").asString().equals("affectedUsers")).findFirst().orElseThrow();
        assertThat(users.path("oldValue").asString()).isEqualTo("500");
        assertThat(users.path("newValue").asString()).isEqualTo("600");
        assertThat(users.path("afterTransmission").asBoolean()).isFalse();
    }

    @Test
    @DisplayName("Una modifica che non cambia nulla non lascia traccia")
    void unchangedDataLeavesNoTrace() throws Exception {

        Map<String, Object> body = incidentBody(AffectedService.CUP, 30, 100, false);
        UUID id = createIncident(body);
        post("/api/incidents/" + id + "/evaluate-significance", 200);

        JsonNode updated = putJson("/api/incidents/" + id, body, 200);

        assertThat(changes(id).size()).isZero();
        assertThat(updated.path("significant").asBoolean()).isFalse();
    }

    @Test
    @DisplayName("Cambio della presa di conoscenza: i termini di pre-notifica e notifica sono ricalcolati")
    void awarenessChangeRecomputesDeadlines() throws Exception {

        Map<String, Object> body = incidentBody(AffectedService.LABORATORIO, 90, 500, false);
        UUID id = createIncident(body);
        activateFlow(id);

        OffsetDateTime newAware = OffsetDateTime.parse((String) body.get("awareAt")).minusHours(2);
        body.put("awareAt", newAware.toString());
        body.put("detectedAt", newAware.minusMinutes(20).toString());
        putJson("/api/incidents/" + id, body, 200);

        JsonNode docs = get("/api/incidents/" + id + "/obligation-documents");
        OffsetDateTime preDue = OffsetDateTime.parse(
            document(docs, ObligationType.PRE_NOTIFICATION).path("dueAt").asString());
        OffsetDateTime notificationDue = OffsetDateTime.parse(
            document(docs, ObligationType.NOTIFICATION_72H).path("dueAt").asString());

        assertThat(preDue.toInstant()).isEqualTo(newAware.plusHours(24).toInstant());
        assertThat(notificationDue.toInstant()).isEqualTo(newAware.plusHours(72).toInstant());
    }

    @Test
    @DisplayName("Dopo la trasmissione: motivazione obbligatoria, presa di conoscenza bloccata, documento trasmesso immutato")
    void editAfterTransmissionRequiresReason() throws Exception {

        Map<String, Object> body = incidentBody(AffectedService.LABORATORIO, 90, 500, false);
        UUID id = createIncident(body);
        classify(id, "ICP-A-1");
        UUID pre = activateFlow(id).get(ObligationType.PRE_NOTIFICATION);
        transmitPreNotification(pre);

        JsonNode versionBefore = get("/api/obligation-documents/" + pre + "/versions").get(0);

        // Senza motivazione: rifiutata
        body.put("affectedUsers", 900);
        JsonNode problem = putJson("/api/incidents/" + id, body, 422);
        assertThat(problem.path("detail").asString()).contains("Motivazione obbligatoria");
        assertThat(changes(id).size()).isZero();

        // Presa di conoscenza: rifiutata anche con motivazione
        Map<String, Object> awareChange = new LinkedHashMap<>(body);
        awareChange.put("awareAt", OffsetDateTime.parse((String) body.get("awareAt")).plusHours(1).toString());
        awareChange.put("changeReason", DIFFERENT);
        putJson("/api/incidents/" + id, awareChange, 409);

        // Con motivazione: accettata e tracciata
        body.put("changeReason", DIFFERENT);
        putJson("/api/incidents/" + id, body, 200);

        JsonNode change = changes(id).get(0);
        assertThat(change.path("field").asString()).isEqualTo("affectedUsers");
        assertThat(change.path("reason").asString()).isEqualTo(DIFFERENT);
        assertThat(change.path("afterTransmission").asBoolean()).isTrue();

        // La versione trasmessa conserva i dati del momento della trasmissione
        JsonNode versionAfter = get("/api/obligation-documents/" + pre + "/versions").get(0);
        assertThat(versionAfter.path("contentSha256").asString())
            .isEqualTo(versionBefore.path("contentSha256").asString());
        JsonNode trail = get("/api/incidents/" + id + "/audit-trail");
        assertThat(trail.path("documents").valueStream()
            .flatMap(d -> d.path("versions").valueStream())
            .allMatch(v -> v.path("integrityVerified").asBoolean())).isTrue();
    }

    @Test
    @DisplayName("Utenti aggiornati fra le fasi: la pre-notifica trasmessa conserva il valore, la notifica usa il nuovo")
    void affectedUsersEvolveAcrossPhases() throws Exception {

        Map<String, Object> body = incidentBody(AffectedService.LABORATORIO, 90, 500, false);
        UUID id = createIncident(body);
        classify(id, "ICP-A-1");
        Map<ObligationType, UUID> docs = activateFlow(id);
        transmitPreNotification(docs.get(ObligationType.PRE_NOTIFICATION));

        // L'infezione risulta più estesa: utenti da 500 a 1.200
        body.put("affectedUsers", 1200);
        body.put("changeReason", "L'analisi ha esteso l'infezione ad altri due presidi");
        putJson("/api/incidents/" + id, body, 200);

        JsonNode preVersion = get("/api/obligation-documents/" + docs.get(ObligationType.PRE_NOTIFICATION)
            + "/versions").valueStream().filter(v -> v.path("finalized").asBoolean()).findFirst().orElseThrow();
        assertThat(json.readTree(preVersion.path("content").asString())
            .path("fields").path("affectedUsers").asInt()).isEqualTo(500);

        JsonNode notificationForm = get("/api/obligation-documents/"
            + docs.get(ObligationType.NOTIFICATION_72H) + "/form");
        JsonNode users = notificationForm.path("fields").valueStream()
            .filter(f -> f.path("key").asString().equals("affectedUsers")).findFirst().orElseThrow();
        assertThat(users.path("value").asInt()).isEqualTo(1200);
    }

    @Test
    @DisplayName("Rilevamento e presa di conoscenza non possono essere nel futuro")
    void futureTimesAreRejected() throws Exception {

        String future = OffsetDateTime.now().plusHours(2).toString();

        Map<String, Object> detected = incidentBody(AffectedService.CUP, 30, 100, false);
        detected.put("detectedAt", future);
        JsonNode problem = postJson("/api/incidents", detected, 400);
        assertThat(problem.path("errors").path("detectedAt").asString()).isEqualTo("non può essere nel futuro");

        Map<String, Object> aware = incidentBody(AffectedService.CUP, 30, 100, false);
        aware.put("awareAt", future);
        problem = postJson("/api/incidents", aware, 400);
        assertThat(problem.path("errors").path("awareAt").asString()).isEqualTo("non può essere nel futuro");

        // Vale anche per la modifica di un incidente esistente
        Map<String, Object> body = incidentBody(AffectedService.CUP, 30, 100, false);
        UUID id = createIncident(body);
        body.put("awareAt", future);
        putJson("/api/incidents/" + id, body, 400);
    }

    @Test
    @DisplayName("La presa di conoscenza non può precedere il rilevamento")
    void awarenessCannotPrecedeDetection() throws Exception {

        Map<String, Object> body = incidentBody(AffectedService.CUP, 30, 100, false);
        OffsetDateTime aware = OffsetDateTime.parse((String) body.get("awareAt"));
        body.put("detectedAt", aware.plusMinutes(10).toString());

        JsonNode problem = postJson("/api/incidents", body, 400);
        assertThat(problem.path("errors").path("awareAt").asString()).isEqualTo("non può precedere il rilevamento");
        assertThat(problem.path("errors").path("detectedAt").asString()).isEqualTo("deve precedere la presa di conoscenza");

        // Stesso istante: ammesso
        body.put("detectedAt", aware.toString());
        UUID id = createIncident(body);

        // In modifica: rilevamento spostato dopo la presa di conoscenza, rifiutato
        body.put("detectedAt", aware.plusMinutes(1).toString());
        putJson("/api/incidents/" + id, body, 400);
        assertThat(get("/api/incidents/" + id + "/changes").size()).isZero();
    }
}
