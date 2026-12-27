
package it.tesi.nis2.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import it.tesi.nis2.entity.TaxonomyPredicate;

/**
 * Accesso ai predicati della Tassonomia Cyber ACN.
 */
public interface TaxonomyPredicateRepository
        extends JpaRepository<TaxonomyPredicate, UUID> {

    /**
     * Predicati di una versione.
     */
    List<TaxonomyPredicate> findByTaxonomyVersionId(UUID versionId);

    /** Query di conteggio delle categorie (predicati) della tassonomia ACN. */
    @org.springframework.data.jpa.repository.Query(
        "select count(p) from TaxonomyPredicate p where p.taxonomyVersion.id = :versionId")
    long countByVersion(UUID versionId);
}
