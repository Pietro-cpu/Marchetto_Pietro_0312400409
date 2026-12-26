package it.tesi.nis2.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import it.tesi.nis2.entity.IncidentChange;

public interface IncidentChangeRepository extends JpaRepository<IncidentChange, UUID> {

    List<IncidentChange> findByIncident_IdOrderByChangedAtAscFieldNameAsc(UUID incidentId);
}
