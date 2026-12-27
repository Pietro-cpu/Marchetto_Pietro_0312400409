package it.tesi.nis2.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import it.tesi.nis2.dto.SignificanceEvaluationResponse;
import it.tesi.nis2.entity.AffectedService;
import it.tesi.nis2.entity.Incident;
import it.tesi.nis2.entity.SignificanceRule;
import it.tesi.nis2.repository.IncidentRepository;
import it.tesi.nis2.repository.SignificanceRuleRepository;

/** Test unitari della regola di significatività (senza database). */
@ExtendWith(MockitoExtension.class)
@DisplayName("Regola di significatività - test unitari")
class SignificanceEvaluationServiceTest {

    @Mock
    private IncidentRepository incidentRepository;

    @Mock
    private SignificanceRuleRepository ruleRepository;

    @InjectMocks
    private SignificanceEvaluationService evaluationService;

    private SignificanceRule rule;

    @BeforeEach
    void setUp() {
        rule = new SignificanceRule();
        rule.setAffectedService(AffectedService.SISTEMI_CLINICI);
        rule.setOutageThresholdMinutes(30);
        rule.setServedUsers(3000);
        rule.setAffectedUsersThresholdPercent(10);
        rule.setConfidentialityBreachSignificant(true);
        rule.setIntegrityBreachSignificant(true);
        rule.setActive(true);
    }

    private static Incident incident(int outage, int users, Boolean confidentiality) {
        return incident(outage, users, confidentiality, false);
    }

    private static Incident incident(int outage, int users, Boolean confidentiality, Boolean integrity) {
        Incident incident = new Incident();
        incident.setAffectedService(AffectedService.SISTEMI_CLINICI);
        incident.setOutageMinutes(outage);
        incident.setAffectedUsers(users);
        incident.setConfidentialityImpact(confidentiality);
        incident.setIntegrityImpact(integrity);
        return incident;
    }

    @Test
    @DisplayName("Durata e percentuale utenti pari alle soglie: significativo")
    void bothThresholdsReachedIsSignificant() {
        var result = SignificanceEvaluationService.apply(incident(30, 300, false), rule);
        assertThat(result.significant()).isTrue();
        assertThat(result.availabilityCriterionMet()).isTrue();
        assertThat(result.affectedUsersPercent()).isEqualTo(10.0);
        assertThat(result.minimumAffectedUsers()).isEqualTo(300);
    }

    @Test
    @DisplayName("Solo la durata raggiunta: non significativo (servono entrambe)")
    void onlyOutageReachedIsNotSignificant() {
        var result = SignificanceEvaluationService.apply(incident(500, 299, false), rule);
        assertThat(result.significant()).isFalse();
        assertThat(result.outageThresholdReached()).isTrue();
        assertThat(result.affectedUsersThresholdReached()).isFalse();
    }

    @Test
    @DisplayName("Solo la percentuale utenti raggiunta: non significativo (servono entrambe)")
    void onlyUsersReachedIsNotSignificant() {
        var result = SignificanceEvaluationService.apply(incident(29, 3000, false), rule);
        assertThat(result.significant()).isFalse();
        assertThat(result.outageThresholdReached()).isFalse();
        assertThat(result.affectedUsersThresholdReached()).isTrue();
    }

    @Test
    @DisplayName("Soglia percentuale non intera: arrotondamento per eccesso e confronto esatto")
    void percentageBoundaryUsesIntegerArithmetic() {
        rule.setServedUsers(2505);          // 10% = 250,5 -> minimo 251 utenti
        assertThat(rule.minimumAffectedUsers()).isEqualTo(251);
        assertThat(SignificanceEvaluationService.apply(incident(30, 251, false), rule).significant()).isTrue();
        assertThat(SignificanceEvaluationService.apply(incident(30, 250, false), rule).significant()).isFalse();
    }

    @Test
    @DisplayName("Perdita di riservatezza su servizio con dati sanitari: significativo anche sotto soglia")
    void confidentialityBreachIsSignificant() {
        var result = SignificanceEvaluationService.apply(incident(1, 1, true), rule);
        assertThat(result.significant()).isTrue();
        assertThat(result.confidentialityBreachTriggered()).isTrue();
    }

    @Test
    @DisplayName("Perdita di integrità: significativo anche sotto soglia")
    void integrityBreachIsSignificant() {
        var result = SignificanceEvaluationService.apply(incident(1, 1, false, true), rule);
        assertThat(result.significant()).isTrue();
        assertThat(result.integrityBreachTriggered()).isTrue();
        assertThat(result.confidentialityBreachTriggered()).isFalse();
    }

    @Test
    @DisplayName("Criterio di integrità disattivato: decide solo la soglia")
    void integrityCriterionDisabled() {
        rule.setIntegrityBreachSignificant(false);
        var result = SignificanceEvaluationService.apply(incident(1, 1, false, true), rule);
        assertThat(result.significant()).isFalse();
    }

    @Test
    @DisplayName("Criterio di riservatezza disattivato: decide solo la soglia")
    void confidentialityCriterionDisabled() {
        rule.setConfidentialityBreachSignificant(false);
        var result = SignificanceEvaluationService.apply(incident(1, 1, true), rule);
        assertThat(result.significant()).isFalse();
    }

    @Test
    @DisplayName("La valutazione registra l'esito sulla scheda incidente")
    void evaluationIsRecordedOnIncident() {
        UUID id = UUID.randomUUID();
        Incident incident = incident(45, 400, false);
        when(incidentRepository.findById(id)).thenReturn(Optional.of(incident));
        when(ruleRepository.findByAffectedService(AffectedService.SISTEMI_CLINICI))
            .thenReturn(Optional.of(rule));

        SignificanceEvaluationResponse result = evaluationService.evaluate(id);

        assertThat(result.significant()).isTrue();
        assertThat(incident.getSignificant()).isTrue();
        assertThat(incident.getSignificanceEvaluatedAt()).isNotNull();
    }

    @Test
    @DisplayName("Regola disattivata: valutazione rifiutata")
    void inactiveRuleIsRejected() {
        UUID id = UUID.randomUUID();
        rule.setActive(false);
        when(incidentRepository.findById(id)).thenReturn(Optional.of(incident(45, 25, false)));
        when(ruleRepository.findByAffectedService(AffectedService.SISTEMI_CLINICI))
            .thenReturn(Optional.of(rule));

        assertThrows(ResponseStatusException.class, () -> evaluationService.evaluate(id));
    }

    @Test
    @DisplayName("Regola mancante o incidente inesistente: valutazione rifiutata")
    void missingRuleOrIncidentIsRejected() {
        UUID id = UUID.randomUUID();
        when(incidentRepository.findById(id)).thenReturn(Optional.empty());
        assertThrows(ResponseStatusException.class, () -> evaluationService.evaluate(id));

        UUID other = UUID.randomUUID();
        when(incidentRepository.findById(other)).thenReturn(Optional.of(incident(45, 25, false)));
        when(ruleRepository.findByAffectedService(AffectedService.SISTEMI_CLINICI))
            .thenReturn(Optional.empty());
        assertThrows(ResponseStatusException.class, () -> evaluationService.evaluate(other));
    }
}
