package it.tesi.nis2.dto;

import java.time.OffsetDateTime;
import java.util.UUID;

import it.tesi.nis2.entity.AffectedService;
import it.tesi.nis2.entity.Incident;
import it.tesi.nis2.entity.IncidentStatus;

/**
 * Dati dell'incidente restituiti dalle API, inclusi stato ed esito della valutazione di significatività.
 */
public record IncidentResponse(
    UUID id,
    String title,
    String description,
    AffectedService affectedService,
    OffsetDateTime detectedAt,
    OffsetDateTime awareAt,
    Integer outageMinutes,
    Integer affectedUsers,
    Boolean confidentialityImpact,
    Boolean integrityImpact,
    Boolean availabilityImpact,
    IncidentStatus status,
    Boolean significant,
    OffsetDateTime significanceEvaluatedAt,
    OffsetDateTime createdAt
) {

    /**
     * Converte l'entità nel formato esposto dalle API.
     */
    public static IncidentResponse fromEntity(Incident incident) {

        return new IncidentResponse(
            incident.getId(),
            incident.getTitle(),
            incident.getDescription(),
            incident.getAffectedService(),
            incident.getDetectedAt(),
            incident.getAwareAt(),
            incident.getOutageMinutes(),
            incident.getAffectedUsers(),
            incident.getConfidentialityImpact(),
            incident.getIntegrityImpact(),
            incident.getAvailabilityImpact(),
            incident.getStatus(),
            incident.getSignificant(),
            incident.getSignificanceEvaluatedAt(),
            incident.getCreatedAt()
        );
    }
}
