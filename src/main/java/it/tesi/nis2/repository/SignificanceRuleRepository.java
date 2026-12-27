
package it.tesi.nis2.repository;

import it.tesi.nis2.entity.SignificanceRule;
import it.tesi.nis2.entity.AffectedService;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

/**
 * Accesso alle regole di significatività.
 */
public interface SignificanceRuleRepository
        extends JpaRepository<SignificanceRule, UUID> {

    /**
     * Regola del servizio indicato (una per servizio).
     */
    Optional<SignificanceRule> findByAffectedService(
            AffectedService affectedService
    );
}
