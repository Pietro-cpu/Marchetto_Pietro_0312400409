package it.tesi.nis2.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import it.tesi.nis2.entity.NormativeTaxonomyEntry;

public interface NormativeTaxonomyEntryRepository
        extends JpaRepository<NormativeTaxonomyEntry, UUID> {

    List<NormativeTaxonomyEntry> findByCategory_IdOrderBySortOrder(
            UUID categoryId);

    /** Voci di una tassonomia con un dato codice (usato per vincolare la classificazione). */
    List<NormativeTaxonomyEntry> findByCategory_TaxonomyVersion_TaxonomyIdAndEntryCode(
            String taxonomyId, String entryCode);

    /** Query di conteggio delle voci (sottocategorie) caricate per una tassonomia. */
    @Query("""
        select count(e) from NormativeTaxonomyEntry e
        where e.category.taxonomyVersion.taxonomyId = :taxonomyId
        """)
    long countEntries(String taxonomyId);
}
