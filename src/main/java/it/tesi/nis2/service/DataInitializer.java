
package it.tesi.nis2.service;

import it.tesi.nis2.entity.AffectedService;
import it.tesi.nis2.entity.SignificanceRule;
import it.tesi.nis2.repository.SignificanceRuleRepository;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class DataInitializer implements CommandLineRunner {

    private final SignificanceRuleRepository ruleRepository;

    public DataInitializer(SignificanceRuleRepository ruleRepository) {
        this.ruleRepository = ruleRepository;
    }

    @Override
    public void run(String... args) {

        // Soglie dichiarate nella sezione "Contestualizzazione" della relazione.
        // CUP: servizio di prenotazione, tollera interruzioni brevi.
        createRule(AffectedService.CUP, 60, 100, false);

        // Sistemi clinici: trattano dati sanitari (art. 9 GDPR), qualsiasi
        // perdita di riservatezza è significativa.
        createRule(AffectedService.SISTEMI_CLINICI, 30, 20, true);

        // IAM: la compromissione di credenziali abilita l'accesso agli altri servizi.
        createRule(AffectedService.IAM, 30, 20, true);
    }

    private void createRule(
            AffectedService service,
            int outageThreshold,
            int usersThreshold,
            boolean confidentialityBreachSignificant) {

        if (ruleRepository.findByAffectedService(service).isPresent()) {
            return;
        }

        SignificanceRule rule = new SignificanceRule();

        rule.setAffectedService(service);
        rule.setOutageThresholdMinutes(outageThreshold);
        rule.setAffectedUsersThreshold(usersThreshold);
        rule.setConfidentialityBreachSignificant(confidentialityBreachSignificant);
        rule.setActive(true);

        ruleRepository.save(rule);
    }
}
