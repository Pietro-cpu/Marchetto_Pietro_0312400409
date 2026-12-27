package it.tesi.nis2.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import it.tesi.nis2.entity.IncidentChange;

/**
 * Accesso allo storico delle modifiche ai dati degli incidenti.
 * <p>
 * Come tutti i repository del progetto estende {@code JpaRepository}: Spring Data genera
 * l'implementazione a partire dal nome dei metodi (es. {@code findByIncident_Id...} diventa
 * una SELECT con WHERE sull'incidente).
 */
public interface IncidentChangeRepository extends JpaRepository<IncidentChange, UUID> {

    /**
     * Modifiche di un incidente in ordine cronologico.
     */
    List<IncidentChange> findByIncident_IdOrderByChangedAtAscFieldNameAsc(UUID incidentId);
}
