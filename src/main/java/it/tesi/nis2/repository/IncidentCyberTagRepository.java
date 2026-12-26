package it.tesi.nis2.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import it.tesi.nis2.entity.IncidentCyberTag;

public interface IncidentCyberTagRepository extends JpaRepository<IncidentCyberTag, UUID> {

    List<IncidentCyberTag> findByIncident_IdOrderByTaggedAtAsc(UUID incidentId);
}
