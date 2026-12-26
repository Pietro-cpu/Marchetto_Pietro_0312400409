package it.tesi.nis2.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import it.tesi.nis2.entity.IncidentCyberTag;

/**
 * Accesso agli attributi TC-ACN associati agli incidenti.
 */
public interface IncidentCyberTagRepository extends JpaRepository<IncidentCyberTag, UUID> {

    /**
     * Attributi di un incidente nell'ordine in cui sono stati associati.
     */
    List<IncidentCyberTag> findByIncident_IdOrderByTaggedAtAsc(UUID incidentId);
}
