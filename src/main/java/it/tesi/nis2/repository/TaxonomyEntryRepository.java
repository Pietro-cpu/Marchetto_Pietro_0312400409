
package it.tesi.nis2.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import it.tesi.nis2.entity.TaxonomyEntry;

public interface TaxonomyEntryRepository
        extends JpaRepository<TaxonomyEntry, UUID> {

    List<TaxonomyEntry> findByPredicateId(UUID predicateId);

    /** Query di conteggio delle voci (sottocategorie) della tassonomia ACN. */
    @org.springframework.data.jpa.repository.Query(
        "select count(e) from TaxonomyEntry e where e.predicate.taxonomyVersion.id = :versionId")
    long countByVersion(UUID versionId);
}
