
package it.tesi.nis2.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;

import it.tesi.nis2.dto.SignificanceRuleRequest;
import it.tesi.nis2.dto.SignificanceRuleResponse;
import it.tesi.nis2.entity.AffectedService;
import it.tesi.nis2.entity.SignificanceRule;
import it.tesi.nis2.repository.SignificanceRuleRepository;

/**
 * API delle regole di significatività (soglie per servizio).
 * <p>
 * Eccezione documentata alla separazione dei livelli: è un CRUD semplice senza regole di
 * dominio, quindi usa direttamente il repository. I vincoli sui valori (es. percentuale fra
 * 1 e 100) sono validati sulla richiesta.
 */
@RestController
@RequestMapping("/api/significance-rules")
public class SignificanceRuleController {

    private final SignificanceRuleRepository ruleRepository;

    public SignificanceRuleController(SignificanceRuleRepository ruleRepository) {
        this.ruleRepository = ruleRepository;
    }

    /**
     * GET /api/significance-rules - regole di tutti i servizi.
     */
    @GetMapping
    public List<SignificanceRuleResponse> getAllRules() {
        return ruleRepository.findAll()
                .stream()
                .map(SignificanceRuleResponse::fromEntity)
                .toList();
    }

    /**
     * PUT /api/significance-rules/{service} - modifica le soglie di un servizio. Le nuove soglie
     * valgono per le valutazioni successive; quelle già registrate non cambiano.
     */
    @PutMapping("/{service}")
    public ResponseEntity<SignificanceRuleResponse> updateRule(
            @PathVariable AffectedService service,
            @Valid @RequestBody SignificanceRuleRequest request) {

        return ruleRepository.findByAffectedService(service)
                .map(rule -> {
                    rule.setOutageThresholdMinutes(
                            request.outageThresholdMinutes());

                    rule.setServedUsers(request.servedUsers());

                    rule.setAffectedUsersThresholdPercent(
                            request.affectedUsersThresholdPercent());

                    rule.setConfidentialityBreachSignificant(
                            request.confidentialityBreachSignificant());

                    rule.setIntegrityBreachSignificant(
                            request.integrityBreachSignificant());

                    rule.setActive(request.active());

                    SignificanceRule savedRule = ruleRepository.save(rule);

                    return ResponseEntity.ok(
                            SignificanceRuleResponse.fromEntity(savedRule));
                })
                .orElse(ResponseEntity.notFound().build());
    }
}
