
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

        createRule(AffectedService.CUP, 60, 100);

        createRule(AffectedService.SISTEMI_CLINICI, 30, 20);

        createRule(AffectedService.IAM, 30, 20);
    }

    private void createRule(
            AffectedService service,
            int outageThreshold,
            int usersThreshold) {

        if (ruleRepository.findByAffectedService(service).isPresent()) {
            return;
        }

        SignificanceRule rule = new SignificanceRule();

        rule.setAffectedService(service);
        rule.setOutageThresholdMinutes(outageThreshold);
        rule.setAffectedUsersThreshold(usersThreshold);
        rule.setActive(true);

        ruleRepository.save(rule);
    }
}
