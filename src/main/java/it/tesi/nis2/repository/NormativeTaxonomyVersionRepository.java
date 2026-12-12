package it.tesi.nis2.repository;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import it.tesi.nis2.entity.NormativeTaxonomyVersion;

public interface NormativeTaxonomyVersionRepository
        extends JpaRepository<NormativeTaxonomyVersion, UUID> {

    Optional<NormativeTaxonomyVersion> findByTaxonomyId(String taxonomyId);
}