package it.tesi.nis2.api;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import tools.jackson.databind.JsonNode;

import it.tesi.nis2.entity.AffectedService;
import it.tesi.nis2.entity.ObligationType;

/**
 * Scenario simulato di riclassificazione tardiva (Azienda sanitaria, servizio
 * SISTEMI_CLINICI), percorribile per intero senza sistemi o dati reali.
 *
 * <ol>
 *   <li>Ransomware cifra i server dei sistemi clinici: 95 minuti di fermo,
 *       2.400 operatori sanitari impattati su 3.000 (80%). Classificazione iniziale ICP-A-1
 *       (infezione: esecuzione di codice malevolo).</li>
 *   <li>Pre-notifica (24h) e notifica (72h) vengono trasmesse.</li>
 *   <li>L'analisi forense, dopo la notifica, rileva l'esfiltrazione di referti:
 *       l'incidente viene riclassificato ICP-A-19 (esfiltrazione di dati).</li>
 *   <li>La notifica 72h trasmessa resta immutata; la relazione finale espone
 *       classificazione precedente, nuova, momento e motivazione.</li>
 * </ol>
 *
 * Il test scrive la traccia di esecuzione in
 * {@code target/scenario-traces/riclassificazione-tardiva.md}.
 */
@DisplayName("Scenario: riclassificazione dopo la notifica delle 72 ore")
class LateReclassificationScenarioTest extends ApiTestSupport {

    private static final String REASON =
        "L'analisi forense del 3° giorno ha rilevato l'esfiltrazione di referti "
        + "clinici verso un server esterno prima della cifratura: l'evento comporta "
        + "perdita di riservatezza di dati sanitari.";

    @Test
    void lateReclassificationKeepsTransmittedDocumentsImmutable() throws Exception {

        StringBuilder trace = new StringBuilder();
        trace.append("# Traccia di esecuzione: riclassificazione tardiva\n\n");
        trace.append("Generata da `LateReclassificationScenarioTest`.\n\n");

        // 1) Registrazione e classificazione iniziale -----------------------
        Map<String, Object> body = incidentBody(AffectedService.SISTEMI_CLINICI, 95, 2400, false);
        body.put("title", "Ransomware sui server dei sistemi clinici");
        body.put("description", "Cifratura dei server applicativi della cartella clinica "
            + "elettronica; reparti in modalità di emergenza cartacea.");
        UUID incidentId = createIncident(body);
        classify(incidentId, "ICP-A-1");

        Map<ObligationType, UUID> docs = activateFlow(incidentId);
        trace.append("Incidente: `").append(incidentId).append("`\n\n");

        // 2) Pre-notifica e notifica 72h trasmesse --------------------------
        Map<String, Object> pre = new LinkedHashMap<>();
        pre.put("contactName", "Responsabile SOC - Mario Rossi");
        pre.put("contactEmail", "soc@asl-esempio.it");
        pre.put("summary", "Ransomware sui server dei sistemi clinici, servizio interrotto.");
        pre.put("suspectedMalicious", true);
        pre.put("crossBorderImpact", false);
        completeAndTransmit(docs.get(ObligationType.PRE_NOTIFICATION), pre);

        Map<String, Object> notification = new LinkedHashMap<>(pre);
        notification.put("severity", "ALTA");
        notification.put("impactAssessment",
            "Fermo dei sistemi clinici per 95 minuti, 2.400 operatori impattati su 3.000.");
        notification.put("indicatorsOfCompromise", "hash del payload, IP del server C2 (simulati)");
        completeAndTransmit(docs.get(ObligationType.NOTIFICATION_72H), notification);

        JsonNode before = get("/api/incidents/" + incidentId + "/audit-trail");
        JsonNode notificationBefore = document(before, "NOTIFICATION_72H");
        String transmittedVersionId = notificationBefore.path("transmittedVersionId").asString();
        JsonNode transmittedBefore = version(notificationBefore, transmittedVersionId);

        appendSnapshot(trace, "Prima della riclassificazione", before);

        // 3) Riclassificazione tardiva --------------------------------------
        JsonNode event = postJson("/api/incidents/" + incidentId + "/reclassifications",
            Map.of("taxonomyId", TAXONOMY, "entryCode", "ICP-A-19", "reason", REASON), 201);

        assertThat(event.path("afterNotificationTransmitted").asBoolean()).isTrue();
        assertThat(event.path("notificationVersionId").asString()).isEqualTo(transmittedVersionId);

        trace.append("## Evento di riclassificazione\n\n")
            .append("| Campo | Valore |\n|---|---|\n")
            .append("| id | `").append(event.path("id").asString()).append("` |\n")
            .append("| da | ").append(event.path("previousTaxonomyId").asString()).append(" / ")
            .append(event.path("previousEntryCode").asString()).append(" |\n")
            .append("| a | ").append(event.path("newTaxonomyId").asString()).append(" / ")
            .append(event.path("newEntryCode").asString()).append(" |\n")
            .append("| momento | ").append(event.path("reclassifiedAt").asString()).append(" |\n")
            .append("| motivazione | ").append(event.path("reason").asString()).append(" |\n")
            .append("| dopo notifica 72h | ").append(event.path("afterNotificationTransmitted").asBoolean()).append(" |\n")
            .append("| versione notifica trasmessa | `").append(event.path("notificationVersionId").asString()).append("` |\n\n");

        // La notifica trasmessa non è più modificabile
        saveDraft(docs.get(ObligationType.NOTIFICATION_72H), notification, 409);

        JsonNode afterReclassification = get("/api/incidents/" + incidentId + "/audit-trail");
        JsonNode notificationAfter = document(afterReclassification, "NOTIFICATION_72H");
        JsonNode transmittedAfter = version(notificationAfter, transmittedVersionId);

        // Immutabilità: stessa versione, stesso hash, stessa classificazione
        assertThat(notificationAfter.path("transmittedVersionId").asString()).isEqualTo(transmittedVersionId);
        assertThat(notificationAfter.path("versions").size()).isEqualTo(notificationBefore.path("versions").size());
        assertThat(transmittedAfter.path("contentSha256").asString())
            .isEqualTo(transmittedBefore.path("contentSha256").asString());
        assertThat(transmittedAfter.path("integrityVerified").asBoolean()).isTrue();
        assertThat(transmittedAfter.path("taxonomyEntryCode").asString()).isEqualTo("ICP-A-1");
        assertThat(afterReclassification.path("currentClassification").path("entryCode").asString())
            .isEqualTo("ICP-A-19");

        appendSnapshot(trace, "Dopo la riclassificazione", afterReclassification);

        // 4) Relazione finale ------------------------------------------------
        Map<String, Object> finalReport = new LinkedHashMap<>(notification);
        finalReport.put("severity", "CRITICA");
        finalReport.put("mitigationMeasures", "Isolamento della rete clinica, ripristino da backup "
            + "offline, reset delle credenziali privilegiate.");
        finalReport.put("detailedDescription", "Accesso iniziale tramite VPN con credenziali "
            + "compromesse, movimento laterale, esfiltrazione e cifratura.");
        finalReport.put("rootCause", "Credenziali VPN compromesse senza MFA.");
        UUID finalId = docs.get(ObligationType.FINAL_REPORT);
        completeAndTransmit(finalId, finalReport);

        JsonNode exported = json.readTree(getBytes(
            "/api/obligation-documents/" + finalId + "/export?format=json"));
        JsonNode history = exported.path("content").path("classificationHistory");

        assertThat(exported.path("version").path("integrityVerified").asBoolean()).isTrue();
        assertThat(exported.path("content").path("fields").path("taxonomyEntryCode").asString()).isEqualTo("ICP-A-19");
        assertThat(history.size()).isEqualTo(1);
        assertThat(history.get(0).path("previousEntryCode").asString()).isEqualTo("ICP-A-1");
        assertThat(history.get(0).path("newEntryCode").asString()).isEqualTo("ICP-A-19");
        assertThat(history.get(0).path("reason").asString()).isEqualTo(REASON);
        assertThat(history.get(0).path("reclassifiedAt").asString()).isNotBlank();

        byte[] pdf = getBytes("/api/obligation-documents/" + finalId + "/export?format=pdf");
        assertThat(new String(pdf, 0, 5, StandardCharsets.US_ASCII)).isEqualTo("%PDF-");

        JsonNode end = get("/api/incidents/" + incidentId + "/audit-trail");
        String finalVersionId = document(end, "FINAL_REPORT").path("finalizedVersionId").asString();
        assertThat(end.path("reclassifications").get(0).path("finalReportVersionId").asString())
            .isEqualTo(finalVersionId);
        assertThat(end.path("status").asString()).isEqualTo("CLOSED");

        // Dopo la relazione finale la classificazione non è più modificabile
        postJson("/api/incidents/" + incidentId + "/reclassifications",
            Map.of("taxonomyId", TAXONOMY, "entryCode", "ICP-A-6", "reason", REASON), 409);

        appendSnapshot(trace, "A chiusura (relazione finale trasmessa)", end);

        Path out = Path.of("target", "scenario-traces", "riclassificazione-tardiva.md");
        Files.createDirectories(out.getParent());
        Files.writeString(out, trace.toString(), StandardCharsets.UTF_8);
    }

    private void completeAndTransmit(UUID documentId, Map<String, Object> fields) throws Exception {
        saveDraft(documentId, fields, 200);
        post("/api/obligation-documents/" + documentId + "/finalize", 200);
        post("/api/obligation-documents/" + documentId + "/transmit", 200);
    }

    private static JsonNode document(JsonNode trail, String type) {
        return trail.path("documents").valueStream()
            .filter(d -> d.path("obligationType").asString().equals(type))
            .findFirst().orElseThrow();
    }

    private static JsonNode version(JsonNode document, String versionId) {
        return document.path("versions").valueStream()
            .filter(v -> v.path("versionId").asString().equals(versionId))
            .findFirst().orElseThrow();
    }

    private static void appendSnapshot(StringBuilder trace, String title, JsonNode trail) {

        trace.append("## ").append(title).append("\n\n");
        trace.append("Stato incidente: **").append(trail.path("status").asString())
            .append("** - classificazione corrente: **")
            .append(trail.path("currentClassification").path("taxonomyId").asString()).append(" / ")
            .append(trail.path("currentClassification").path("entryCode").asString()).append("**\n\n");
        trace.append("| Adempimento | Stato | Versione | Id versione | Finalizzata | Trasmessa | Classif. nel documento | SHA-256 | Integrità |\n");
        trace.append("|---|---|:-:|---|:-:|:-:|:-:|---|:-:|\n");

        trail.path("documents").forEach(d -> d.path("versions").forEach(v -> trace
            .append("| ").append(d.path("obligationType").asString())
            .append(" | ").append(d.path("status").asString())
            .append(" | ").append(v.path("versionNumber").asInt())
            .append(" | `").append(v.path("versionId").asString()).append("`")
            .append(" | ").append(v.path("finalized").asBoolean() ? "sì" : "no")
            .append(" | ").append(v.path("versionId").asString()
                .equals(d.path("transmittedVersionId").asString()) ? "**sì**" : "no")
            .append(" | ").append(v.path("taxonomyEntryCode").asString("-"))
            .append(" | `").append(v.path("contentSha256").asString(), 0, 16).append("…`")
            .append(" | ").append(v.path("integrityVerified").asBoolean() ? "ok" : "KO")
            .append(" |\n")));

        trace.append("\n");
    }
}
