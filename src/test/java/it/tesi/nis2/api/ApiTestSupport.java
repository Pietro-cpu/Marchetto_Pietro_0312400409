package it.tesi.nis2.api;

import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import it.tesi.nis2.entity.AffectedService;
import it.tesi.nis2.entity.ObligationType;
import it.tesi.nis2.validation.FieldSource;
import it.tesi.nis2.validation.ObligationField;

/**
 * Supporto ai test di integrazione: avvia l'applicazione completa (controller,
 * servizi, JPA su H2) e la usa esclusivamente tramite l'API REST, come
 * farebbe l'interfaccia web.
 */
@SpringBootTest
@AutoConfigureMockMvc
abstract class ApiTestSupport {

    protected static final String TAXONOMY = "NIS-ESSENZIALI-2025";

    @Autowired
    protected MockMvc mvc;

    @Autowired
    protected ObjectMapper json;

    // --- HTTP ---------------------------------------------------------------

    protected JsonNode call(MockHttpServletRequestBuilder request, int expectedStatus) throws Exception {

        MvcResult result = mvc.perform(request).andReturn();
        int status = result.getResponse().getStatus();
        String body = result.getResponse().getContentAsString();

        if (status != expectedStatus) {
            throw new AssertionError("Atteso HTTP " + expectedStatus + " ma ricevuto "
                + status + " per " + result.getRequest().getRequestURI() + ": " + body);
        }

        return body.isBlank() ? json.createObjectNode() : json.readTree(body);
    }

    protected JsonNode postJson(String url, Object body, int expectedStatus) throws Exception {
        return call(MockMvcRequestBuilders.post(url).contentType(MediaType.APPLICATION_JSON)
            .content(json.writeValueAsString(body)), expectedStatus);
    }

    protected JsonNode post(String url, int expectedStatus) throws Exception {
        return call(MockMvcRequestBuilders.post(url),
            expectedStatus);
    }

    protected JsonNode putJson(String url, Object body, int expectedStatus) throws Exception {
        return call(MockMvcRequestBuilders.put(url).contentType(MediaType.APPLICATION_JSON)
            .content(json.writeValueAsString(body)), expectedStatus);
    }

    protected JsonNode get(String url) throws Exception {
        return call(MockMvcRequestBuilders.get(url), 200);
    }

    protected byte[] getBytes(String url) throws Exception {
        return mvc.perform(MockMvcRequestBuilders.get(url)).andReturn().getResponse().getContentAsByteArray();
    }

    // --- Dati di dominio ----------------------------------------------------

    protected Map<String, Object> incidentBody(
            AffectedService service, int outageMinutes, int affectedUsers,
            Boolean confidentialityImpact) {

        OffsetDateTime aware = OffsetDateTime.now().minusHours(1).truncatedTo(ChronoUnit.SECONDS);

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("title", "Incidente di test su " + service);
        body.put("description", "Incidente simulato per i test automatici.");
        body.put("affectedService", service.name());
        body.put("detectedAt", aware.minusMinutes(20).toString());
        body.put("awareAt", aware.toString());
        body.put("outageMinutes", outageMinutes);
        body.put("affectedUsers", affectedUsers);
        body.put("confidentialityImpact", confidentialityImpact);
        body.put("integrityImpact", false);
        body.put("availabilityImpact", true);
        return body;
    }

    protected UUID createIncident(AffectedService service, int outageMinutes, int affectedUsers)
            throws Exception {
        return createIncident(incidentBody(service, outageMinutes, affectedUsers, false));
    }

    protected UUID createIncident(Map<String, Object> body) throws Exception {
        return UUID.fromString(postJson("/api/incidents", body, 201).path("id").asString());
    }

    protected void classify(UUID incidentId, String entryCode) throws Exception {
        postJson("/api/incidents/" + incidentId + "/classification",
            Map.of("taxonomyId", TAXONOMY, "entryCode", entryCode), 201);
    }

    /** Attiva il flusso e restituisce l'id del documento per ciascun adempimento. */
    protected Map<ObligationType, UUID> activateFlow(UUID incidentId) throws Exception {

        JsonNode docs = post("/api/incidents/" + incidentId + "/obligation-documents", 200);

        Map<ObligationType, UUID> ids = new LinkedHashMap<>();
        docs.forEach(d -> ids.put(
            ObligationType.valueOf(d.path("obligationType").asString()),
            UUID.fromString(d.path("id").asString())));
        return ids;
    }

    /** Valori validi per tutti i campi operatore previsti dall'adempimento. */
    protected static Map<String, Object> completeOperatorFields(ObligationType type) {

        Map<String, Object> fields = new LinkedHashMap<>();

        for (ObligationField field : ObligationField.applicableTo(type)) {

            if (field.getSource() != FieldSource.OPERATOR) {
                continue;
            }

            Object value = switch (field.getType()) {
                case EMAIL -> "soc@asl-esempio.it";
                case BOOLEAN -> false;
                case CHOICE -> field.getAllowedValues().get(2);
                case INTEGER -> 1;
                case DATETIME -> OffsetDateTime.now().toString();
                case TEXT -> "Valore di test per " + field.getLabel();
            };

            fields.put(field.getKey(), value);
        }

        return fields;
    }

    protected JsonNode saveDraft(UUID documentId, Map<String, Object> fields, int expectedStatus)
            throws Exception {
        return postJson("/api/obligation-documents/" + documentId + "/drafts",
            Map.of("fields", fields), expectedStatus);
    }
}
