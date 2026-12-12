
package it.tesi.nis2.repository;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import it.tesi.nis2.entity.TaxonomyVersion;

public interface TaxonomyVersionRepository
        extends JpaRepository<TaxonomyVersion, UUID> {

    Optional<TaxonomyVersion> findByNamespaceAndSourceVersion(
        String namespace, Integer sourceVersion
    );
}
