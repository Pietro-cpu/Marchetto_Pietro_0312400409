package it.tesi.nis2.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import it.tesi.nis2.entity.ObligationDocumentVersion;

public interface ObligationDocumentVersionRepository
        extends JpaRepository<ObligationDocumentVersion, UUID> {

    List<ObligationDocumentVersion> findByDocument_IdOrderByVersionNumber(
        UUID documentId
    );

    Optional<ObligationDocumentVersion>
        findTopByDocument_IdOrderByVersionNumberDesc(UUID documentId);
}