package it.tesi.nis2.api;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import tools.jackson.databind.JsonNode;

import it.tesi.nis2.entity.AffectedService;

/**
 * Scenari di soglia: un incidente immediatamente al di sopra dei criteri
 * dichiarati attiva il flusso di notifica, uno immediatamente al di sotto no.
 *
 * <p>Criteri dichiarati (sezione "Contestualizzazione" della relazione):
 * <pre>
 *   servizio         durata (min)  utenti  violazione riservatezza
 *   CUP                   60         100          no
 *   SISTEMI_CLINICI       30          20          sì
 *   IAM                   30          20          sì
 * </pre>
 * Il valore di soglia è il primo valore che rende l'incidente significativo:
 * "immediatamente sopra" = soglia, "immediatamente sotto" = soglia - 1.
 */
@DisplayName("Scenari di soglia di significatività")
class NotificationThresholdScenarioTest extends ApiTestSupport {

    @Test
    @DisplayName("Le regole configurate coincidono con i criteri dichiarati in relazione")
    void configuredRulesMatchDeclaredCriteria() throws Exception {

        JsonNode rules = get("/api/significance-rules");

        Map<String, int[]> declared = Map.of(
            "CUP", new int[] {60, 100, 0},
            "SISTEMI_CLINICI", new int[] {30, 20, 1},
            "IAM", new int[] {30, 20, 1});

        assertThat(rules.size()).isEqualTo(declared.size());

        rules.forEach(rule -> {
            int[] expected = declared.get(rule.path("affectedService").asString());
            assertThat(rule.path("outageThresholdMinutes").asInt()).isEqualTo(expected[0]);
            assertThat(rule.path("affectedUsersThreshold").asInt()).isEqualTo(expected[1]);
            assertThat(rule.path("confidentialityBreachSignificant").asBoolean())
                .isEqualTo(expected[2] == 1);
        });
    }

    @Test
    @DisplayName("Scenario 1 - immediatamente sopra la soglia: il flusso di notifica si attiva")
    void incidentJustAboveThresholdActivatesNotificationFlow() throws Exception {

        // Sistemi clinici: 30 minuti di interruzione = soglia raggiunta
        UUID incidentId = createIncident(AffectedService.SISTEMI_CLINICI, 30, 19);

        JsonNode documents = post("/api/incidents/" + incidentId + "/obligation-documents", 200);

        assertThat(documents.size()).isEqualTo(3);
        assertThat(documents.findValuesAsString("obligationType"))
            .containsExactly("PRE_NOTIFICATION", "NOTIFICATION_72H", "FINAL_REPORT");

        JsonNode incident = get("/api/incidents/" + incidentId);
        assertThat(incident.path("significant").asBoolean()).isTrue();
        assertThat(incident.path("status").asString()).isEqualTo("UNDER_ASSESSMENT");
    }

    @Test
    @DisplayName("Scenario 2 - immediatamente sotto la soglia: il flusso di notifica non si attiva")
    void incidentJustBelowThresholdDoesNotActivateNotificationFlow() throws Exception {

        // Sistemi clinici: 29 minuti e 19 utenti, nessuna perdita di riservatezza
        UUID incidentId = createIncident(AffectedService.SISTEMI_CLINICI, 29, 19);

        JsonNode problem = post("/api/incidents/" + incidentId + "/obligation-documents", 422);

        assertThat(problem.path("title").asString()).isEqualTo("Flusso di notifica non attivato");
        assertThat(problem.path("evaluation").path("significant").asBoolean()).isFalse();
        assertThat(problem.path("evaluation").path("outageThresholdReached").asBoolean()).isFalse();
        assertThat(problem.path("evaluation").path("affectedUsersThresholdReached").asBoolean()).isFalse();

        assertThat(get("/api/incidents/" + incidentId + "/obligation-documents").size()).isZero();

        JsonNode incident = get("/api/incidents/" + incidentId);
        assertThat(incident.path("significant").asBoolean()).isFalse();
        assertThat(incident.path("status").asString()).isEqualTo("OPEN");
    }

    @ParameterizedTest(name = "{0}: durata {1} min, utenti {2} -> significativo = {3}")
    @CsvSource({
        // servizio,        durata, utenti, atteso
        "CUP,               60,     0,      true",
        "CUP,               59,     99,     false",
        "CUP,               0,      100,    true",
        "SISTEMI_CLINICI,   30,     0,      true",
        "SISTEMI_CLINICI,   29,     19,     false",
        "SISTEMI_CLINICI,   0,      20,     true",
        "IAM,               30,     0,      true",
        "IAM,               29,     19,     false",
        "IAM,               0,      20,     true",
    })
    @DisplayName("Confini di soglia per ciascun servizio critico")
    void thresholdBoundariesForEachService(
            AffectedService service, int outage, int users, boolean expected) throws Exception {

        UUID incidentId = createIncident(service, outage, users);

        post("/api/incidents/" + incidentId + "/obligation-documents", expected ? 200 : 422);

        assertThat(get("/api/incidents/" + incidentId).path("significant").asBoolean())
            .isEqualTo(expected);
    }

    @ParameterizedTest(name = "{0}: perdita di riservatezza -> significativo = {1}")
    @CsvSource({"SISTEMI_CLINICI, true", "IAM, true", "CUP, false"})
    @DisplayName("Criterio sulla categoria di dati: perdita di riservatezza sotto soglia")
    void confidentialityBreachCriterion(AffectedService service, boolean expected) throws Exception {

        UUID incidentId = createIncident(incidentBody(service, 1, 1, true));

        post("/api/incidents/" + incidentId + "/obligation-documents", expected ? 200 : 422);
    }
}
