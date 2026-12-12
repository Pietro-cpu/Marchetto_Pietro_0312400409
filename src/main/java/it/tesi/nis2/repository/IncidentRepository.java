
package it.tesi.nis2.repository;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import it.tesi.nis2.entity.Incident;

public interface IncidentRepository
        extends JpaRepository<Incident, UUID> {

}
