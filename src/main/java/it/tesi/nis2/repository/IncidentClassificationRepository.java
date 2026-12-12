
package it.tesi.nis2.repository;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import it.tesi.nis2.entity.IncidentClassification;

public interface IncidentClassificationRepository
        extends JpaRepository<IncidentClassification, UUID> {

    Optional<IncidentClassification> findByIncident_Id(UUID incidentId);
}
