package it.tesi.nis2.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import it.tesi.nis2.entity.ObligationDocumentVersion;

/**
 * Accesso alle versioni dei documenti. Le versioni si aggiungono e si leggono, ma non si
 * modificano né si cancellano.
 */
public interface ObligationDocumentVersionRepository
        extends JpaRepository<ObligationDocumentVersion, UUID> {

    /**
     * Tutte le versioni di un documento, dalla prima all'ultima.
     */
    List<ObligationDocumentVersion> findByDocument_IdOrderByVersionNumber(
        UUID documentId
    );

    Optional<ObligationDocumentVersion>
        /**
         * Ultima versione del documento (numero di versione più alto).
         */
        findTopByDocument_IdOrderByVersionNumberDesc(UUID documentId);
}