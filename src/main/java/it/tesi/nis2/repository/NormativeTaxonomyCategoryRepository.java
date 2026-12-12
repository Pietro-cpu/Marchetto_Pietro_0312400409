package it.tesi.nis2.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import it.tesi.nis2.entity.NormativeTaxonomyCategory;

public interface NormativeTaxonomyCategoryRepository
        extends JpaRepository<NormativeTaxonomyCategory, UUID> {

    List<NormativeTaxonomyCategory> findByTaxonomyVersion_IdOrderBySortOrder(
            UUID versionId);
}