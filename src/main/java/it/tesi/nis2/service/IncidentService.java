
package it.tesi.nis2.service;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import it.tesi.nis2.dto.IncidentRequest;
import it.tesi.nis2.dto.IncidentResponse;
import it.tesi.nis2.entity.Incident;
import it.tesi.nis2.entity.IncidentStatus;
import it.tesi.nis2.repository.IncidentRepository;

@Service
public class IncidentService {

    private final IncidentRepository repository;

    public IncidentService(IncidentRepository repository) {
        this.repository = repository;
    }

    // Registrazione di un nuovo incidente
    @Transactional
    public IncidentResponse create(IncidentRequest request) {

        // Creazione dell'entità
        Incident incident = new Incident();

        apply(incident, request);

        // Salvataggio nel database
        Incident saved = repository.save(incident);

        // Conversione in DTO di risposta
        return IncidentResponse.fromEntity(saved);
    }

    /**
     * Aggiornamento dei dati dell'incidente (es. aumento degli utenti impattati
     * fra pre-notifica e notifica). I documenti già finalizzati o trasmessi
     * conservano i valori del momento in cui sono stati congelati.
     */
    @Transactional
    public IncidentResponse update(UUID id, IncidentRequest request) {

        Incident incident = repository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Incidente non trovato"
            ));

        if (incident.getStatus() == IncidentStatus.CLOSED) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "L'incidente è chiuso: i dati non sono più modificabili"
            );
        }

        apply(incident, request);

        // I dati sono cambiati: la significatività va rivalutata
        incident.setSignificant(null);
        incident.setSignificanceEvaluatedAt(null);

        return IncidentResponse.fromEntity(incident);
    }

    private static void apply(Incident incident, IncidentRequest request) {

        // Trasferimento dei dati dal DTO all'entità
        incident.setTitle(request.title());
        incident.setDescription(request.description());
        incident.setAffectedService(request.affectedService());
        incident.setDetectedAt(request.detectedAt());
        incident.setAwareAt(request.awareAt());
        incident.setOutageMinutes(request.outageMinutes());
        incident.setAffectedUsers(request.affectedUsers());
        incident.setConfidentialityImpact(
            request.confidentialityImpact()
        );

        incident.setIntegrityImpact(
            request.integrityImpact()
        );

        incident.setAvailabilityImpact(
            request.availabilityImpact()
        );
    }

    // Recupero di tutti gli incidenti
    @Transactional(readOnly = true)
    public List<IncidentResponse> findAll() {

        return repository.findAll()
                .stream()
                .map(IncidentResponse::fromEntity)
                .toList();
    }

    // Recupero di un incidente tramite ID
    @Transactional(readOnly = true)
    public IncidentResponse findById(UUID id) {

        Incident incident = repository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Incidente non trovato"
            ));

        return IncidentResponse.fromEntity(incident);
    }
}
