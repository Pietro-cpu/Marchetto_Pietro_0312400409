package it.tesi.nis2.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import it.tesi.nis2.entity.NormativeTaxonomyEntry;

public interface NormativeTaxonomyEntryRepository
        extends JpaRepository<NormativeTaxonomyEntry, UUID> {

    List<NormativeTaxonomyEntry> findByCategory_IdOrderBySortOrder(
            UUID categoryId);
}