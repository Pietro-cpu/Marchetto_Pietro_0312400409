
package it.tesi.nis2.repository;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import it.tesi.nis2.entity.TaxonomyVersion;

/**
 * Accesso alle versioni importate della Tassonomia Cyber ACN.
 */
public interface TaxonomyVersionRepository
        extends JpaRepository<TaxonomyVersion, UUID> {

    /**
     * Versione con namespace e numero di versione indicati: serve a non importare due volte lo stesso file.
     */
    Optional<TaxonomyVersion> findByNamespaceAndSourceVersion(
        String namespace, Integer sourceVersion
    );
}
