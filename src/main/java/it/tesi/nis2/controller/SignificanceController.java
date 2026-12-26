
package it.tesi.nis2.controller;

import java.util.UUID;

import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import it.tesi.nis2.dto.SignificanceEvaluationResponse;
import it.tesi.nis2.service.SignificanceEvaluationService;

/**
 * Valutazione della significatività di un incidente con le regole del servizio coinvolto.
 */
@RestController
@RequestMapping("/api/incidents")
public class SignificanceController {

    private final SignificanceEvaluationService evaluationService;

    public SignificanceController(
            SignificanceEvaluationService evaluationService) {
        this.evaluationService = evaluationService;
    }

    /**
     * POST /api/incidents/{id}/evaluate-significance - applica i criteri, registra l'esito
     * sull'incidente e restituisce il dettaglio di ogni criterio (valore, soglia, superato sì/no).
     */
    @PostMapping("/{id}/evaluate-significance")
    public SignificanceEvaluationResponse evaluate(
            @PathVariable UUID id) {

        return evaluationService.evaluate(id);
    }
}
