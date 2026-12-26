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
 * Traduzione uniforme degli errori di dominio in risposte RFC 9457
 * (application/problem+json).
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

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

    @ExceptionHandler(NotificationFlowNotActivatedException.class)
    public ProblemDetail handleFlowNotActivated(NotificationFlowNotActivatedException e) {

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
            HttpStatus.UNPROCESSABLE_ENTITY, e.getMessage());
        problem.setTitle("Flusso di notifica non attivato");
        problem.setProperty("evaluation", e.getEvaluation());
        return problem;
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ProblemDetail handleResponseStatus(ResponseStatusException e) {

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
            e.getStatusCode(), e.getReason() == null ? e.getMessage() : e.getReason());
        problem.setTitle(HttpStatus.valueOf(e.getStatusCode().value()).getReasonPhrase());
        return problem;
    }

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

    @ExceptionHandler(IncidentFieldException.class)
    public ProblemDetail handleIncidentFields(IncidentFieldException e) {

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.getMessage());
        problem.setTitle("Bad Request");
        problem.setProperty("errors", e.getErrors());
        return problem;
    }
}
