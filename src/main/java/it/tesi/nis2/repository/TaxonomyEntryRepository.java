
package it.tesi.nis2.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import it.tesi.nis2.entity.TaxonomyEntry;

public interface TaxonomyEntryRepository
        extends JpaRepository<TaxonomyEntry, UUID> {

    List<TaxonomyEntry> findByPredicateId(UUID predicateId);
}
