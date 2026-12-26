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
 * organizzativo (struttura sanitaria: CUP, sistemi clinici, laboratorio analisi).
 *
 * <p>Regola (sezione 4.1 della relazione), per il servizio coinvolto S con
 * regola R(S) attiva:
 * <pre>
 *   significativo  ⇔  ( durata ≥ R(S).sogliaDurata
 *                       ∧ utenti × 100 ≥ R(S).sogliaPercentuale × R(S).bacinoUtenti )
 *                  ∨  ( R(S).riservatezzaSignificativa ∧ perditaRiservatezza )
 *                  ∨  ( R(S).integritàSignificativa    ∧ perditaIntegrità )
 * </pre>
 * Il confronto percentuale è svolto in aritmetica intera per evitare errori
 * di arrotondamento sul valore di confine. Il valore di soglia è il primo
 * valore che attiva il flusso di notifica.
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

    /**
     * Valuta l'incidente indicato e registra l'esito sulla scheda (chiamato dall'API
     * "Valuta significatività"). Restituisce 404 se l'incidente non esiste.
     */
    @Transactional
    public SignificanceEvaluationResponse evaluate(UUID incidentId) {

        Incident incident = incidentRepository.findById(incidentId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Incidente non trovato: " + incidentId));

        return evaluateAndRecord(incident);
    }

    /**
     * Cerca la regola del servizio coinvolto, la applica e salva sull'incidente l'esito e il
     * momento della valutazione. È usato anche all'attivazione del flusso di notifica, così
     * l'attivazione si basa sempre su una valutazione aggiornata.
     * <p>
     * Errore 409 se per il servizio non esiste una regola o se la regola è disattivata.
     */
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

    /**
     * Applica la regola all'incidente senza effetti collaterali (funzione pura): stesso input,
     * stesso output. Per questo è verificata direttamente dai test di unità sui valori di soglia.
     */
    static SignificanceEvaluationResponse apply(Incident incident, SignificanceRule rule) {

        // Valori mancanti trattati come zero: un dato non indicato non può superare una soglia
        int outage = incident.getOutageMinutes() == null ? 0 : incident.getOutageMinutes();
        int users = incident.getAffectedUsers() == null ? 0 : incident.getAffectedUsers();
        int served = rule.getServedUsers();
        int percentThreshold = rule.getAffectedUsersThresholdPercent();

        // Criterio di disponibilità: durata E percentuale di utenti devono essere raggiunte entrambe.
        // La percentuale è confrontata senza divisioni (utenti × 100 ≥ soglia% × bacino), così il
        // valore di confine non dipende da arrotondamenti: 300 su 3.000 al 10% è esattamente in soglia.
        boolean outageReached = outage >= rule.getOutageThresholdMinutes();
        boolean usersReached = (long) users * 100 >= (long) percentThreshold * served;
        boolean availabilityCriterion = outageReached && usersReached;

        // Criteri indipendenti: una perdita di riservatezza o integrità confermata basta da sola,
        // se la regola del servizio la considera significativa
        boolean confidentialityTriggered =
                Boolean.TRUE.equals(rule.getConfidentialityBreachSignificant())
                && Boolean.TRUE.equals(incident.getConfidentialityImpact());
        boolean integrityTriggered =
                Boolean.TRUE.equals(rule.getIntegrityBreachSignificant())
                && Boolean.TRUE.equals(incident.getIntegrityImpact());

        boolean significant = availabilityCriterion || confidentialityTriggered || integrityTriggered;

        // Percentuale con due decimali, solo per mostrarla all'operatore (non usata nel confronto)
        double percent = Math.round(users * 10000.0 / served) / 100.0;

        // Messaggio spiegato all'operatore, distinguendo il caso "una sola soglia raggiunta"
        String message;
        if (significant) {
            message = "Incidente significativo: flusso di notifica al CSIRT Italia attivabile.";
        } else if (outageReached || usersReached) {
            message = "Incidente sotto soglia: durata e percentuale di utenti devono essere "
                    + "raggiunte entrambe. Nessun obbligo di notifica.";
        } else {
            message = "Incidente sotto le soglie di significatività: nessun obbligo di notifica.";
        }

        return new SignificanceEvaluationResponse(
                incident.getId(),
                incident.getAffectedService(),
                significant,
                outageReached,
                usersReached,
                availabilityCriterion,
                confidentialityTriggered,
                integrityTriggered,
                outage,
                users,
                percent,
                rule.getOutageThresholdMinutes(),
                served,
                percentThreshold,
                rule.minimumAffectedUsers(),
                message
        );
    }
}
