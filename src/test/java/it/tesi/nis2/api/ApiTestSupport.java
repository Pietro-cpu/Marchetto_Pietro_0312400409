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

    /**
     * Tassonomia ufficiale usata per classificare gli incidenti nei test.
     */
    protected static final String TAXONOMY = "DPCM-111-2025-ICP";

    /**
     * Client HTTP simulato: chiama i controller senza avviare un server web reale.
     */
    @Autowired
    protected MockMvc mvc;

    @Autowired
    protected ObjectMapper json;

    // --- HTTP ---------------------------------------------------------------

    /**
     * Esegue la richiesta e verifica il codice HTTP atteso; se è diverso il test fallisce mostrando
     * indirizzo e risposta, così l'errore è subito comprensibile. Restituisce il corpo JSON.
     */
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

    /**
     * POST con corpo JSON.
     */
    protected JsonNode postJson(String url, Object body, int expectedStatus) throws Exception {
        return call(MockMvcRequestBuilders.post(url).contentType(MediaType.APPLICATION_JSON)
            .content(json.writeValueAsString(body)), expectedStatus);
    }

    /**
     * POST senza corpo (es. attivazione del flusso, finalizzazione, trasmissione).
     */
    protected JsonNode post(String url, int expectedStatus) throws Exception {
        return call(MockMvcRequestBuilders.post(url),
            expectedStatus);
    }

    /**
     * PUT con corpo JSON (es. salvataggio della bozza, modifica dell'incidente).
     */
    protected JsonNode putJson(String url, Object body, int expectedStatus) throws Exception {
        return call(MockMvcRequestBuilders.put(url).contentType(MediaType.APPLICATION_JSON)
            .content(json.writeValueAsString(body)), expectedStatus);
    }

    /**
     * GET che si aspetta HTTP 200.
     */
    protected JsonNode get(String url) throws Exception {
        return call(MockMvcRequestBuilders.get(url), 200);
    }

    /**
     * GET di un file (PDF o JSON esportato) come sequenza di byte.
     */
    protected byte[] getBytes(String url) throws Exception {
        return mvc.perform(MockMvcRequestBuilders.get(url)).andReturn().getResponse().getContentAsByteArray();
    }

    // --- Dati di dominio ----------------------------------------------------

    /**
     * Dati di un incidente di prova: servizio colpito, durata dell'interruzione, utenti coinvolti ed
     * eventuale violazione di riservatezza; i tempi sono nel passato e in ordine corretto.
     */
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

    /**
     * Registra un incidente con i valori indicati e restituisce il suo identificativo.
     */
    protected UUID createIncident(AffectedService service, int outageMinutes, int affectedUsers)
            throws Exception {
        return createIncident(incidentBody(service, outageMinutes, affectedUsers, false));
    }

    /**
     * Registra un incidente con il corpo indicato e restituisce il suo identificativo.
     */
    protected UUID createIncident(Map<String, Object> body) throws Exception {
        return UUID.fromString(postJson("/api/incidents", body, 201).path("id").asString());
    }

    /**
     * Assegna all'incidente la voce indicata della tassonomia ufficiale.
     */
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

    /**
     * Salva una bozza del documento con i campi indicati e verifica il codice HTTP atteso.
     */
    protected JsonNode saveDraft(UUID documentId, Map<String, Object> fields, int expectedStatus)
            throws Exception {
        return postJson("/api/obligation-documents/" + documentId + "/drafts",
            Map.of("fields", fields), expectedStatus);
    }
}
