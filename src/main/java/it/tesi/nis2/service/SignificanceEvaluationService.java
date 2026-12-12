
package it.tesi.nis2.service;

import org.springframework.stereotype.Service;

import it.tesi.nis2.dto.SignificanceEvaluationResponse;
import it.tesi.nis2.entity.Incident;
import it.tesi.nis2.entity.SignificanceRule;
import it.tesi.nis2.repository.IncidentRepository;
import it.tesi.nis2.repository.SignificanceRuleRepository;

import java.util.UUID;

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

    public SignificanceEvaluationResponse evaluate(UUID incidentId) {

        Incident incident = incidentRepository.findById(incidentId)
                .orElseThrow(() -> new RuntimeException(
                        "Incidente non trovato: " + incidentId));

        SignificanceRule rule = ruleRepository
                .findByAffectedService(incident.getAffectedService())
                .orElseThrow(() -> new RuntimeException(
                        "Nessuna regola configurata per il servizio"));

        if (!Boolean.TRUE.equals(rule.getActive())) {
            throw new IllegalStateException(
                    "La regola di significatività per questo servizio è disattivata");
        }

        boolean outageReached =
                incident.getOutageMinutes() >= rule.getOutageThresholdMinutes();

        boolean usersReached =
                incident.getAffectedUsers() >= rule.getAffectedUsersThreshold();

        boolean significant = outageReached || usersReached;

        String message;

        if (significant) {
            message = "Incidente significativo secondo le regole operative configurate.";
        } else {
            message = "Incidente sotto le soglie operative configurate.";
        }

        return new SignificanceEvaluationResponse(
                incident.getId(),
                incident.getAffectedService(),
                significant,
                outageReached,
                usersReached,
                incident.getOutageMinutes(),
                incident.getAffectedUsers(),
                rule.getOutageThresholdMinutes(),
                rule.getAffectedUsersThreshold(),
                message
        );
    }
}
