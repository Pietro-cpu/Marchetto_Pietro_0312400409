package it.tesi.nis2.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import it.tesi.nis2.entity.NormativeTaxonomyCategory;

/**
 * Accesso alle categorie delle tassonomie normative.
 */
public interface NormativeTaxonomyCategoryRepository
        extends JpaRepository<NormativeTaxonomyCategory, UUID> {

    /**
     * Categorie di una versione, nell'ordine del documento ufficiale.
     */
    List<NormativeTaxonomyCategory> findByTaxonomyVersion_IdOrderBySortOrder(
            UUID versionId);

    /** Query di conteggio delle categorie caricate per una tassonomia. */
    @Query("""
        select count(c) from NormativeTaxonomyCategory c
        where c.taxonomyVersion.taxonomyId = :taxonomyId
        """)
    long countCategories(String taxonomyId);
}
