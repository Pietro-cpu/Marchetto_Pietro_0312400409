package it.tesi.nis2.service;

import java.time.OffsetDateTime;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import it.tesi.nis2.dto.SignificanceEvaluationResponse;
import it.tesi.nis2.entity.Incident;
import it.tesi.nis2.entity.SignificanceRule;
import it.tesi.nis2.repository.IncidentRepository;
import it.tesi.nis2.repository.SignificanceRuleRepository;

/**
 * Applica i criteri di significatività dichiarati per il contesto
 * organizzativo (struttura sanitaria: CUP, sistemi clinici, IAM).
 *
 * <p>Regola, per il servizio coinvolto S con regola R(S) attiva:
 * <pre>
 *   significativo  ⇔  durata  ≥ R(S).sogliaDurata
 *                  ∨  utenti  ≥ R(S).sogliaUtenti
 *                  ∨  (R(S).violazioneRiservatezzaSignificativa ∧ impattoRiservatezza)
 * </pre>
 * Il valore di soglia è il primo valore che attiva il flusso di notifica.
 * L'esito positivo è la condizione necessaria per creare i documenti di
 * adempimento (vedi {@link ObligationDocumentService#createForIncident}).
 */
@Service
public class SignificanceEvaluationService {

    private final IncidentRepository incidentRepository;
    private final SignificanceRuleRepository ruleRepository;

    public SignificanceEvaluationService(
            IncidentRepository incidentRepository,
            SignificanceRuleRepository ruleRepository) {
        this.incidentRepository = incidentRepository;
        this.ruleRepository = ruleRepository;
    }

    /** Valuta l'incidente e registra l'esito sulla scheda. */
    @Transactional
    public SignificanceEvaluationResponse evaluate(UUID incidentId) {

        Incident incident = incidentRepository.findById(incidentId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Incidente non trovato: " + incidentId));

        return evaluateAndRecord(incident);
    }

    @Transactional
    public SignificanceEvaluationResponse evaluateAndRecord(Incident incident) {

        SignificanceRule rule = ruleRepository
                .findByAffectedService(incident.getAffectedService())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Nessuna regola di significatività configurata per il servizio "
                            + incident.getAffectedService()));

        if (!Boolean.TRUE.equals(rule.getActive())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "La regola di significatività per questo servizio è disattivata");
        }

        SignificanceEvaluationResponse result = apply(incident, rule);

        incident.setSignificant(result.significant());
        incident.setSignificanceEvaluatedAt(OffsetDateTime.now());

        return result;
    }

    /** Funzione pura: applica la regola all'incidente senza effetti collaterali. */
    static SignificanceEvaluationResponse apply(Incident incident, SignificanceRule rule) {

        int outage = incident.getOutageMinutes() == null ? 0 : incident.getOutageMinutes();
        int users = incident.getAffectedUsers() == null ? 0 : incident.getAffectedUsers();

        boolean outageReached = outage >= rule.getOutageThresholdMinutes();
        boolean usersReached = users >= rule.getAffectedUsersThreshold();
        boolean confidentialityTriggered =
                Boolean.TRUE.equals(rule.getConfidentialityBreachSignificant())
                && Boolean.TRUE.equals(incident.getConfidentialityImpact());

        boolean significant = outageReached || usersReached || confidentialityTriggered;

        String message = significant
                ? "Incidente significativo: flusso di notifica al CSIRT Italia attivabile."
                : "Incidente sotto le soglie di significatività: nessun obbligo di notifica.";

        return new SignificanceEvaluationResponse(
                incident.getId(),
                incident.getAffectedService(),
                significant,
                outageReached,
                usersReached,
                confidentialityTriggered,
                outage,
                users,
                rule.getOutageThresholdMinutes(),
                rule.getAffectedUsersThreshold(),
                message
        );
    }
}
