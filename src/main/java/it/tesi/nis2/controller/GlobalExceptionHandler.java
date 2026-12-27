package it.tesi.nis2.controller;

import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

import it.tesi.nis2.service.NotificationFlowNotActivatedException;
import it.tesi.nis2.validation.IncidentFieldException;
import it.tesi.nis2.validation.ObligationValidationException;

/**
 * Traduzione uniforme degli errori in risposte RFC 9457 (application/problem+json).
 * <p>
 * I service segnalano gli errori con eccezioni; questa classe le intercetta per tutti i
 * controller e produce un corpo JSON con {@code status}, {@code title}, {@code detail} e,
 * quando serve, dettagli aggiuntivi (campi mancanti, errori per campo, esito della
 * valutazione di significatività). L'interfaccia web usa questi dettagli per evidenziare
 * i singoli campi del modulo.
 * <p>
 * Codici usati: 400 richiesta non valida, 404 risorsa inesistente, 409 operazione in
 * conflitto con lo stato (es. documento già trasmesso), 422 regola di dominio non
 * rispettata (es. documento incompleto, incidente sotto soglia).
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    /**
     * Documento di adempimento incompleto o non valido (HTTP 422): restituisce l'elenco dei campi
     * in violazione, ciascuno con il motivo, per l'adempimento indicato.
     */
    @ExceptionHandler(ObligationValidationException.class)
    public ProblemDetail handleObligationValidation(ObligationValidationException e) {

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
            HttpStatus.UNPROCESSABLE_ENTITY,
            "La " + e.getObligationType().label()
                + " non rispetta i campi obbligatori previsti per l'adempimento");
        problem.setTitle("Documento di adempimento incompleto o non valido");
        problem.setProperty("obligationType", e.getObligationType());
        problem.setProperty("violations", e.getViolations());
        return problem;
    }

    /**
     * Tentativo di attivare il flusso di notifica per un incidente sotto soglia (HTTP 422):
     * restituisce l'esito dettagliato di ogni criterio di significatività.
     */
    @ExceptionHandler(NotificationFlowNotActivatedException.class)
    public ProblemDetail handleFlowNotActivated(NotificationFlowNotActivatedException e) {

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
            HttpStatus.UNPROCESSABLE_ENTITY, e.getMessage());
        problem.setTitle("Flusso di notifica non attivato");
        problem.setProperty("evaluation", e.getEvaluation());
        return problem;
    }

    /**
     * Errori con codice HTTP esplicito sollevati dai service (404, 409, 422...).
     */
    @ExceptionHandler(ResponseStatusException.class)
    public ProblemDetail handleResponseStatus(ResponseStatusException e) {

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
            e.getStatusCode(), e.getReason() == null ? e.getMessage() : e.getReason());
        problem.setTitle(HttpStatus.valueOf(e.getStatusCode().value()).getReasonPhrase());
        return problem;
    }

    /**
     * Errori di validazione delle richieste ({@code @NotNull}, {@code @Size}, {@code @PastOrPresent}...),
     * restituiti come mappa campo → messaggio (HTTP 400).
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail handleBeanValidation(MethodArgumentNotValidException e) {

        Map<String, String> errors = e.getBindingResult().getFieldErrors().stream()
            .collect(Collectors.toMap(
                fe -> fe.getField(),
                fe -> String.valueOf(fe.getDefaultMessage()),
                (a, b) -> a + "; " + b));

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
            HttpStatus.BAD_REQUEST, "Richiesta non valida");
        problem.setProperty("errors", errors);
        return problem;
    }

    /**
     * Errori di coerenza fra campi della scheda incidente (es. presa di conoscenza precedente al
     * rilevamento), nello stesso formato della validazione dei singoli campi (HTTP 400).
     */
    @ExceptionHandler(IncidentFieldException.class)
    public ProblemDetail handleIncidentFields(IncidentFieldException e) {

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.getMessage());
        problem.setTitle("Bad Request");
        problem.setProperty("errors", e.getErrors());
        return problem;
    }
}
