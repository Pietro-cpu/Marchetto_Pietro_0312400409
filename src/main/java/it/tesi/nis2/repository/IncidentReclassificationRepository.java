
package it.tesi.nis2.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import it.tesi.nis2.entity.IncidentReclassification;

/**
 * Accesso agli eventi di riclassificazione.
 */
public interface IncidentReclassificationRepository
        extends JpaRepository<IncidentReclassification, UUID> {

    /**
     * Riclassificazioni di un incidente, dalla più vecchia alla più recente.
     */
    List<IncidentReclassification> findByIncident_IdOrderByReclassifiedAtAsc(
        UUID incidentId
    );
}
