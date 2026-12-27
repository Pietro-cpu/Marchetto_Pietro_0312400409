
package it.tesi.nis2.repository;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import it.tesi.nis2.entity.IncidentClassification;

/**
 * Accesso alla classificazione corrente degli incidenti.
 */
public interface IncidentClassificationRepository
        extends JpaRepository<IncidentClassification, UUID> {

    /**
     * Classificazione corrente dell'incidente, se presente.
     */
    Optional<IncidentClassification> findByIncident_Id(UUID incidentId);
}
