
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

@RestController
@RequestMapping("/api/significance-rules")
public class SignificanceRuleController {

    private final SignificanceRuleRepository ruleRepository;

    public SignificanceRuleController(SignificanceRuleRepository ruleRepository) {
        this.ruleRepository = ruleRepository;
    }

    // Recupera tutte le regole
    @GetMapping
    public List<SignificanceRuleResponse> getAllRules() {
        return ruleRepository.findAll()
                .stream()
                .map(SignificanceRuleResponse::fromEntity)
                .toList();
    }

    // Modifica una regola esistente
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
