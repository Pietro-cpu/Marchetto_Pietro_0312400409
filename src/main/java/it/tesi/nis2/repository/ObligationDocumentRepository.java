package it.tesi.nis2.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import it.tesi.nis2.entity.ObligationDocument;

public interface ObligationDocumentRepository
        extends JpaRepository<ObligationDocument, UUID> {

    List<ObligationDocument> findByIncident_Id(UUID incidentId);

    Optional<ObligationDocument> findByIncident_IdAndObligationType(
        UUID incidentId,
        it.tesi.nis2.entity.ObligationType obligationType
    );
}