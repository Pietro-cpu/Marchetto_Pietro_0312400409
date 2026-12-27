package it.tesi.nis2.service;

import it.tesi.nis2.dto.SignificanceEvaluationResponse;

/**
 * L'incidente non supera i criteri di significatività: il flusso di notifica
 * non viene attivato e i documenti di adempimento non vengono creati.
 */
public class NotificationFlowNotActivatedException extends RuntimeException {

    private final SignificanceEvaluationResponse evaluation;

    public NotificationFlowNotActivatedException(SignificanceEvaluationResponse evaluation) {
        super("Incidente sotto le soglie di significatività: flusso di notifica non attivato");
        this.evaluation = evaluation;
    }

    /**
     * Esito dettagliato della valutazione, restituito all'interfaccia per spiegare il rifiuto.
     */
    public SignificanceEvaluationResponse getEvaluation() {
        return evaluation;
    }
}
