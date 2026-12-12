
package it.tesi.nis2.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import it.tesi.nis2.entity.TaxonomyPredicate;

public interface TaxonomyPredicateRepository
        extends JpaRepository<TaxonomyPredicate, UUID> {

    List<TaxonomyPredicate> findByTaxonomyVersionId(UUID versionId);

    /** Query di conteggio delle categorie (predicati) della tassonomia ACN. */
    @org.springframework.data.jpa.repository.Query(
        "select count(p) from TaxonomyPredicate p where p.taxonomyVersion.id = :versionId")
    long countByVersion(UUID versionId);
}
