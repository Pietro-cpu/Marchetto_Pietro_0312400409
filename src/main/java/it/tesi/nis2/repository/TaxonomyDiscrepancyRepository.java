package it.tesi.nis2.repository;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import it.tesi.nis2.entity.TaxonomyDiscrepancy;

/**
 * Accesso alla tabella delle discrepanze.
 */
public interface TaxonomyDiscrepancyRepository
        extends JpaRepository<TaxonomyDiscrepancy, UUID> {

    /**
     * Riga della tabella relativa a una voce ufficiale.
     */
    Optional<TaxonomyDiscrepancy> findByEntry_Id(UUID entryId);
}