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
 * <p>Criteri dichiarati (sezione 4.1 della relazione):
 * <pre>
 *   servizio         durata (min)  bacino  % utenti  utenti minimi  riservatezza  integrità
 *   CUP                  120        8.000     20%        1.600          sì           sì
 *   SISTEMI_CLINICI       30        3.000     10%          300          sì           sì
 *   LABORATORIO           60        2.500     15%          375          sì           sì
 *
 *   significativo ⇔ (durata ≥ soglia ∧ %utenti ≥ soglia) ∨ riservatezza ∨ integrità
 * </pre>
 * Il valore di soglia è il primo valore che rende l'incidente significativo:
 * "immediatamente sopra" = soglia, "immediatamente sotto" = soglia - 1 su
 * uno dei due criteri congiunti, con l'altro raggiunto.
 */
@DisplayName("Scenari di soglia di significatività")
class NotificationThresholdScenarioTest extends ApiTestSupport {

    @Test
    @DisplayName("Le regole configurate coincidono con i criteri dichiarati in relazione")
    void configuredRulesMatchDeclaredCriteria() throws Exception {

        JsonNode rules = get("/api/significance-rules");

        // durata, bacino, percentuale, utenti minimi
        Map<String, int[]> declared = Map.of(
            "CUP", new int[] {120, 8000, 20, 1600},
            "SISTEMI_CLINICI", new int[] {30, 3000, 10, 300},
            "LABORATORIO", new int[] {60, 2500, 15, 375});

        assertThat(rules.size()).isEqualTo(declared.size());

        rules.forEach(rule -> {
            int[] expected = declared.get(rule.path("affectedService").asString());
            assertThat(rule.path("outageThresholdMinutes").asInt()).isEqualTo(expected[0]);
            assertThat(rule.path("servedUsers").asInt()).isEqualTo(expected[1]);
            assertThat(rule.path("affectedUsersThresholdPercent").asInt()).isEqualTo(expected[2]);
            assertThat(rule.path("minimumAffectedUsers").asInt()).isEqualTo(expected[3]);
            assertThat(rule.path("confidentialityBreachSignificant").asBoolean()).isTrue();
            assertThat(rule.path("integrityBreachSignificant").asBoolean()).isTrue();
        });
    }

    @Test
    @DisplayName("Scenario 1 - immediatamente sopra la soglia: il flusso di notifica si attiva")
    void incidentJustAboveThresholdActivatesNotificationFlow() throws Exception {

        // Sistemi clinici: 30 minuti e 300 utenti su 3.000 (10%) = entrambe le soglie raggiunte
        UUID incidentId = createIncident(AffectedService.SISTEMI_CLINICI, 30, 300);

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

        // Sistemi clinici: durata raggiunta (30 min) ma 299 utenti su 3.000 (9,97%),
        // nessuna perdita di riservatezza o integrità
        UUID incidentId = createIncident(AffectedService.SISTEMI_CLINICI, 30, 299);

        JsonNode problem = post("/api/incidents/" + incidentId + "/obligation-documents", 422);

        assertThat(problem.path("title").asString()).isEqualTo("Flusso di notifica non attivato");
        JsonNode evaluation = problem.path("evaluation");
        assertThat(evaluation.path("significant").asBoolean()).isFalse();
        assertThat(evaluation.path("outageThresholdReached").asBoolean()).isTrue();
        assertThat(evaluation.path("affectedUsersThresholdReached").asBoolean()).isFalse();
        assertThat(evaluation.path("availabilityCriterionMet").asBoolean()).isFalse();
        assertThat(evaluation.path("minimumAffectedUsers").asInt()).isEqualTo(300);

        assertThat(get("/api/incidents/" + incidentId + "/obligation-documents").size()).isZero();

        JsonNode incident = get("/api/incidents/" + incidentId);
        assertThat(incident.path("significant").asBoolean()).isFalse();
        assertThat(incident.path("status").asString()).isEqualTo("OPEN");
    }

    @ParameterizedTest(name = "{0}: durata {1} min, utenti {2} -> significativo = {3}")
    @CsvSource({
        // servizio,        durata, utenti, atteso
        "CUP,               120,    1600,   true",
        "CUP,               119,    1600,   false",
        "CUP,               120,    1599,   false",
        "CUP,               600,    0,      false",
        "SISTEMI_CLINICI,   30,     300,    true",
        "SISTEMI_CLINICI,   29,     300,    false",
        "SISTEMI_CLINICI,   30,     299,    false",
        "SISTEMI_CLINICI,   0,      3000,   false",
        "LABORATORIO,       60,     375,    true",
        "LABORATORIO,       59,     375,    false",
        "LABORATORIO,       60,     374,    false",
    })
    @DisplayName("Confini di soglia per ciascun servizio critico (durata E percentuale utenti)")
    void thresholdBoundariesForEachService(
            AffectedService service, int outage, int users, boolean expected) throws Exception {

        UUID incidentId = createIncident(service, outage, users);

        post("/api/incidents/" + incidentId + "/obligation-documents", expected ? 200 : 422);

        assertThat(get("/api/incidents/" + incidentId).path("significant").asBoolean())
            .isEqualTo(expected);
    }

    @ParameterizedTest(name = "{0}: perdita di riservatezza sotto soglia -> significativo")
    @CsvSource({"CUP", "SISTEMI_CLINICI", "LABORATORIO"})
    @DisplayName("Criterio indipendente: perdita di riservatezza confermata")
    void confidentialityBreachCriterion(AffectedService service) throws Exception {

        UUID incidentId = createIncident(incidentBody(service, 1, 1, true));

        post("/api/incidents/" + incidentId + "/obligation-documents", 200);
    }

    @ParameterizedTest(name = "{0}: perdita di integrità sotto soglia -> significativo")
    @CsvSource({"CUP", "SISTEMI_CLINICI", "LABORATORIO"})
    @DisplayName("Criterio indipendente: perdita di integrità confermata")
    void integrityBreachCriterion(AffectedService service) throws Exception {

        Map<String, Object> body = incidentBody(service, 1, 1, false);
        body.put("integrityImpact", true);
        UUID incidentId = createIncident(body);

        post("/api/incidents/" + incidentId + "/obligation-documents", 200);
    }
}
