
package it.tesi.nis2.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import it.tesi.nis2.entity.IncidentReclassification;

public interface IncidentReclassificationRepository
        extends JpaRepository<IncidentReclassification, UUID> {

    List<IncidentReclassification> findByIncident_IdOrderByReclassifiedAtAsc(
        UUID incidentId
    );
}
