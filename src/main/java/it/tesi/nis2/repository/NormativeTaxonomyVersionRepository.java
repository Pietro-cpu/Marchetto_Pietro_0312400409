package it.tesi.nis2.repository;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import it.tesi.nis2.entity.NormativeTaxonomyVersion;

/**
 * Accesso alle versioni delle tassonomie normative.
 */
public interface NormativeTaxonomyVersionRepository
        extends JpaRepository<NormativeTaxonomyVersion, UUID> {

    /**
     * Versione con l'identificativo indicato (es. DPCM-111-2025-ICP).
     */
    Optional<NormativeTaxonomyVersion> findByTaxonomyId(String taxonomyId);
}