package it.tesi.nis2.repository;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import it.tesi.nis2.entity.TaxonomyDiscrepancy;

public interface TaxonomyDiscrepancyRepository
        extends JpaRepository<TaxonomyDiscrepancy, UUID> {

    Optional<TaxonomyDiscrepancy> findByEntry_Id(UUID entryId);
}