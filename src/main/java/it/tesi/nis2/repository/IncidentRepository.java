
package it.tesi.nis2.repository;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import it.tesi.nis2.entity.Incident;

/**
 * Accesso agli incidenti: le operazioni standard (salvataggio, ricerca per id, elenco) sono
 * fornite da {@code JpaRepository}.
 */
public interface IncidentRepository
        extends JpaRepository<Incident, UUID> {

}
