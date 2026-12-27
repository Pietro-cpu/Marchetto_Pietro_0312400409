package it.tesi.nis2.api;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import tools.jackson.databind.JsonNode;

import it.tesi.nis2.entity.AffectedService;
import it.tesi.nis2.entity.ObligationType;
import it.tesi.nis2.validation.ObligationField;
import it.tesi.nis2.validation.Requirement;

/**
 * Validazione differenziata per adempimento: un documento incompleto viene
 * rifiutato per ciascuno dei tre adempimenti, con l'elenco esatto dei campi
 * obbligatori mancanti ricavato dal catalogo.
 */
@DisplayName("Validazione differenziata dei documenti di adempimento")
class ObligationValidationTest extends ApiTestSupport {

    private Map<ObligationType, UUID> newFlow(boolean classified) throws Exception {
        UUID incidentId = createIncident(AffectedService.SISTEMI_CLINICI, 45, 400);
        if (classified) {
            classify(incidentId, "ICP-A-1");
        }
        return activateFlow(incidentId);
    }

    @ParameterizedTest(name = "{0}: documento incompleto rifiutato")
    @EnumSource(ObligationType.class)
    @DisplayName("Rifiuto di un documento incompleto per ciascun adempimento")
    void incompleteDocumentIsRejected(ObligationType type) throws Exception {

        UUID documentId = newFlow(false).get(type);

        // Bozza con un solo campo: il salvataggio in bozza è ammesso...
        saveDraft(documentId, Map.of("contactName", "Mario Rossi"), 200);

        // ...la finalizzazione no.
        JsonNode problem = post("/api/obligation-documents/" + documentId + "/finalize", 422);

        assertThat(problem.path("obligationType").asString()).isEqualTo(type.name());

        List<String> missing = problem.path("violations").valueStream()
            .filter(v -> v.path("code").asString().equals("MISSING"))
            .map(v -> v.path("field").asString())
            .toList();

        // Campi obbligatori attesi: tutti i REQUIRED del catalogo esclusi quelli
        // compilati (contactName) o riusati dalla scheda incidente.
        List<String> expected = ObligationField.applicableTo(type).stream()
            .filter(f -> f.requirementFor(type) == Requirement.REQUIRED)
            .filter(f -> f != ObligationField.CONTACT_NAME)
            .filter(f -> f.getSource() != it.tesi.nis2.validation.FieldSource.INCIDENT)
            .map(ObligationField::getKey)
            .toList();

        assertThat(missing).containsExactlyInAnyOrderElementsOf(expected);

        // Il documento resta in bozza
        JsonNode docs = get("/api/obligation-documents/" + documentId + "/form");
        assertThat(docs.path("status").asString()).isEqualTo("DRAFT");
    }

    @ParameterizedTest(name = "{0}: documento completo finalizzato")
    @EnumSource(ObligationType.class)
    @DisplayName("Un documento completo viene finalizzato")
    void completeDocumentIsFinalized(ObligationType type) throws Exception {

        UUID documentId = newFlow(true).get(type);

        saveDraft(documentId, completeOperatorFields(type), 200);

        JsonNode version = post("/api/obligation-documents/" + documentId + "/finalize", 200);

        assertThat(version.path("finalized").asBoolean()).isTrue();
        assertThat(version.path("contentSha256").asString()).hasSize(64);
    }

    @Test
    @DisplayName("La notifica 72h richiede la classificazione secondo la tassonomia")
    void notificationRequiresClassification() throws Exception {

        UUID documentId = newFlow(false).get(ObligationType.NOTIFICATION_72H);
        saveDraft(documentId, completeOperatorFields(ObligationType.NOTIFICATION_72H), 200);

        JsonNode problem = post("/api/obligation-documents/" + documentId + "/finalize", 422);

        assertThat(problem.path("violations").findValuesAsString("field"))
            .containsExactlyInAnyOrder("taxonomyId", "taxonomyEntryCode", "taxonomyEntryDescription");
    }

    @Test
    @DisplayName("Bozza: rifiutato un campo non previsto per l'adempimento")
    void draftRejectsFieldNotApplicable() throws Exception {

        UUID documentId = newFlow(false).get(ObligationType.PRE_NOTIFICATION);

        JsonNode problem = saveDraft(documentId,
            Map.of("rootCause", "Ransomware"), 422);

        assertThat(problem.path("violations").get(0).path("code").asString())
            .isEqualTo("NOT_APPLICABLE");
    }

    @Test
    @DisplayName("Bozza: rifiutati campi riusati in sola lettura, sconosciuti o di tipo errato")
    void draftRejectsReadOnlyUnknownAndInvalidFields() throws Exception {

        UUID documentId = newFlow(false).get(ObligationType.NOTIFICATION_72H);

        Map<String, Object> fields = new HashMap<>();
        fields.put("incidentTitle", "Titolo modificato a mano");
        fields.put("campoInventato", "x");
        fields.put("contactEmail", "non-una-email");
        fields.put("severity", "GRAVISSIMA");
        fields.put("suspectedMalicious", "forse");

        JsonNode problem = saveDraft(documentId, fields, 422);

        Map<String, String> codes = new HashMap<>();
        problem.path("violations").forEach(v ->
            codes.put(v.path("field").asString(), v.path("code").asString()));

        assertThat(codes).containsExactlyInAnyOrderEntriesOf(Map.of(
            "incidentTitle", "READ_ONLY",
            "campoInventato", "UNKNOWN_FIELD",
            "contactEmail", "INVALID_VALUE",
            "severity", "INVALID_VALUE",
            "suspectedMalicious", "INVALID_TYPE"));
    }

    @Test
    @DisplayName("Trasmissione: rispettato l'ordine pre-notifica, notifica, relazione finale")
    void transmissionOrderIsEnforced() throws Exception {

        UUID documentId = newFlow(true).get(ObligationType.NOTIFICATION_72H);
        saveDraft(documentId, completeOperatorFields(ObligationType.NOTIFICATION_72H), 200);
        post("/api/obligation-documents/" + documentId + "/finalize", 200);

        JsonNode problem = post("/api/obligation-documents/" + documentId + "/transmit", 409);
        assertThat(problem.path("detail").asString()).contains("PRE_NOTIFICATION");
    }

    @Test
    @DisplayName("Riuso dati: i campi della pre-notifica sono proposti nella notifica")
    void notificationFormReusesPreNotificationData() throws Exception {

        Map<ObligationType, UUID> flow = newFlow(true);

        saveDraft(flow.get(ObligationType.PRE_NOTIFICATION), Map.of(
            "contactName", "Mario Rossi",
            "contactEmail", "mario.rossi@asl-esempio.it",
            "summary", "Indisponibilità dei sistemi clinici"), 200);

        JsonNode form = get("/api/obligation-documents/"
            + flow.get(ObligationType.NOTIFICATION_72H) + "/form");

        Map<String, JsonNode> fields = new HashMap<>();
        form.path("fields").forEach(f -> fields.put(f.path("key").asString(), f));

        assertThat(fields.get("contactName").path("value").asString()).isEqualTo("Mario Rossi");
        assertThat(fields.get("contactName").path("reusedFrom").asString()).isEqualTo("PRE_NOTIFICATION");
        assertThat(fields.get("taxonomyEntryCode").path("value").asString()).isEqualTo("ICP-A-1");
        assertThat(fields.get("incidentTitle").path("source").asString()).isEqualTo("INCIDENT");
    }
}
