package it.tesi.nis2.service;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import static org.junit.jupiter.api.Assertions.assertThrows;
import it.tesi.nis2.dto.SignificanceEvaluationResponse;
import it.tesi.nis2.entity.AffectedService;
import it.tesi.nis2.entity.Incident;
import it.tesi.nis2.entity.SignificanceRule;
import it.tesi.nis2.repository.IncidentRepository;
import it.tesi.nis2.repository.SignificanceRuleRepository;

@ExtendWith(MockitoExtension.class)
class SignificanceEvaluationServiceTest {

    @Mock
    private IncidentRepository incidentRepository;

    @Mock
    private SignificanceRuleRepository ruleRepository;

    @InjectMocks
    private SignificanceEvaluationService evaluationService;

    private UUID incidentId;
    private SignificanceRule rule;

    @BeforeEach
    void setUp() {
        incidentId = UUID.randomUUID();

        rule = new SignificanceRule();
        rule.setAffectedService(AffectedService.SISTEMI_CLINICI);
        rule.setOutageThresholdMinutes(30);
        rule.setAffectedUsersThreshold(20);
        rule.setActive(true);
    }

    @Test
    void shouldRecognizeIncidentAboveThreshold() {

        Incident incident = new Incident();
        incident.setAffectedService(AffectedService.SISTEMI_CLINICI);
        incident.setOutageMinutes(45);
        incident.setAffectedUsers(25);

        when(incidentRepository.findById(incidentId))
                .thenReturn(Optional.of(incident));

        when(ruleRepository.findByAffectedService(
                AffectedService.SISTEMI_CLINICI))
                .thenReturn(Optional.of(rule));

        SignificanceEvaluationResponse result =
                evaluationService.evaluate(incidentId);

        assertTrue(result.significant());
        assertTrue(result.outageThresholdReached());
        assertTrue(result.affectedUsersThresholdReached());
    }

    @Test
    void shouldRecognizeIncidentBelowThreshold() {

        Incident incident = new Incident();
        incident.setAffectedService(AffectedService.SISTEMI_CLINICI);
        incident.setOutageMinutes(15);
        incident.setAffectedUsers(10);

        when(incidentRepository.findById(incidentId))
                .thenReturn(Optional.of(incident));

        when(ruleRepository.findByAffectedService(
                AffectedService.SISTEMI_CLINICI))
                .thenReturn(Optional.of(rule));

        SignificanceEvaluationResponse result =
                evaluationService.evaluate(incidentId);

        assertFalse(result.significant());
        assertFalse(result.outageThresholdReached());
        assertFalse(result.affectedUsersThresholdReached());
    }
    
    @Test
    void shouldRecognizeIncidentExactlyAtThreshold() {

        Incident incident = new Incident();

        incident.setAffectedService(AffectedService.SISTEMI_CLINICI);
        incident.setOutageMinutes(30);
        incident.setAffectedUsers(10);

        when(incidentRepository.findById(incidentId))
                .thenReturn(Optional.of(incident));

        when(ruleRepository.findByAffectedService(AffectedService.SISTEMI_CLINICI))
                .thenReturn(Optional.of(rule));

        SignificanceEvaluationResponse result =
                evaluationService.evaluate(incidentId);

        assertTrue(result.significant());
        assertTrue(result.outageThresholdReached());
        assertFalse(result.affectedUsersThresholdReached());
    }
    @Test
    void shouldRejectEvaluationWhenRuleIsInactive() {

        Incident incident = new Incident();

        incident.setAffectedService(AffectedService.SISTEMI_CLINICI);
        incident.setOutageMinutes(45);
        incident.setAffectedUsers(25);

        rule.setActive(false);

        when(incidentRepository.findById(incidentId))
                .thenReturn(Optional.of(incident));

        when(ruleRepository.findByAffectedService(AffectedService.SISTEMI_CLINICI))
                .thenReturn(Optional.of(rule));

        assertThrows(IllegalStateException.class,
                () -> evaluationService.evaluate(incidentId));
    }
    @Test
    void shouldRejectEvaluationWhenRuleDoesNotExist() {

        Incident incident = new Incident();

        incident.setAffectedService(AffectedService.SISTEMI_CLINICI);
        incident.setOutageMinutes(45);
        incident.setAffectedUsers(25);

        when(incidentRepository.findById(incidentId))
                .thenReturn(Optional.of(incident));

        when(ruleRepository.findByAffectedService(AffectedService.SISTEMI_CLINICI))
                .thenReturn(Optional.empty());

        assertThrows(RuntimeException.class,
                () -> evaluationService.evaluate(incidentId));
    }
    @Test
    void shouldRejectEvaluationWhenIncidentDoesNotExist() {

        when(incidentRepository.findById(incidentId))
                .thenReturn(Optional.empty());

        assertThrows(RuntimeException.class,
                () -> evaluationService.evaluate(incidentId));
    }
}

