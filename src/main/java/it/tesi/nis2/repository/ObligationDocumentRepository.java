package it.tesi.nis2.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import it.tesi.nis2.entity.ObligationDocument;

/**
 * Accesso ai documenti di adempimento.
 */
public interface ObligationDocumentRepository
        extends JpaRepository<ObligationDocument, UUID> {

    /**
     * Documenti di adempimento di un incidente.
     */
    List<ObligationDocument> findByIncident_Id(UUID incidentId);

    /**
     * Documento di un incidente per un dato adempimento (al massimo uno per tipo).
     */
    Optional<ObligationDocument> findByIncident_IdAndObligationType(
        UUID incidentId,
        it.tesi.nis2.entity.ObligationType obligationType
    );
}