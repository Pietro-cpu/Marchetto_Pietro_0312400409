
package it.tesi.nis2.service;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import it.tesi.nis2.dto.IncidentChangeResponse;
import it.tesi.nis2.dto.IncidentRequest;
import it.tesi.nis2.dto.IncidentResponse;
import it.tesi.nis2.entity.Incident;
import it.tesi.nis2.entity.IncidentChange;
import it.tesi.nis2.entity.IncidentStatus;
import it.tesi.nis2.entity.ObligationDocument;
import it.tesi.nis2.entity.ObligationDocumentStatus;
import it.tesi.nis2.entity.ObligationType;
import it.tesi.nis2.repository.IncidentChangeRepository;
import it.tesi.nis2.repository.IncidentRepository;
import it.tesi.nis2.repository.ObligationDocumentRepository;
import it.tesi.nis2.validation.IncidentFieldException;

/**
 * Regole di dominio della scheda incidente: registrazione, modifica tracciata e consultazione.
 * <p>
 * Oltre alla validazione dei singoli campi (fatta sulla richiesta), qui si controlla la
 * coerenza fra i campi e si applicano le regole che dipendono dallo stato dell'incidente
 * e dei suoi documenti di adempimento.
 */
@Service
public class IncidentService {

    private final IncidentRepository repository;
    private final IncidentChangeRepository changeRepository;
    private final ObligationDocumentRepository documentRepository;
    private final Clock clock;

    public IncidentService(IncidentRepository repository,
            IncidentChangeRepository changeRepository,
            ObligationDocumentRepository documentRepository,
            Clock clock) {
        this.repository = repository;
        this.changeRepository = changeRepository;
        this.documentRepository = documentRepository;
        this.clock = clock;
    }

    /**
     * Registra un nuovo incidente dopo aver verificato la coerenza degli orari. L'incidente nasce
     * nello stato OPEN e senza valutazione di significatività.
     */
    @Transactional
    public IncidentResponse create(IncidentRequest request) {

        checkTimeOrder(request);

        // Creazione dell'entità
        Incident incident = new Incident();

        apply(incident, request);

        // Salvataggio nel database
        Incident saved = repository.save(incident);

        // Conversione in DTO di risposta
        return IncidentResponse.fromEntity(saved);
    }

    /**
     * Modifica dei dati dell'incidente (correzione di un errore o aggiornamento,
     * es. aumento degli utenti impattati fra pre-notifica e notifica).
     *
     * Regole:
     * - un incidente chiuso non è modificabile;
     * - ogni campo cambiato è registrato nello storico append-only
     *   (valore precedente, nuovo valore, momento, motivazione);
     * - dopo la trasmissione di almeno un documento la motivazione è
     *   obbligatoria e la presa di conoscenza non è più modificabile, perché
     *   su di essa sono calcolati i termini e l'eventuale ritardo già registrato;
     * - se cambia la presa di conoscenza, i termini dei documenti non ancora
     *   trasmessi sono ricalcolati;
     * - se cambia un dato usato dalla valutazione, la significatività va rivalutata.
     * I documenti già finalizzati o trasmessi conservano i valori congelati.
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

        checkTimeOrder(request);

        Map<String, String[]> diff = diff(incident, request);
        // Nessun campo cambiato: niente da registrare nello storico
        if (diff.isEmpty()) {
            return IncidentResponse.fromEntity(incident);
        }

        List<ObligationDocument> documents = documentRepository.findByIncident_Id(id);
        // Basta un documento trasmesso per rendere obbligatoria la motivazione
        boolean afterTransmission = documents.stream()
            .anyMatch(d -> d.getStatus() == ObligationDocumentStatus.TRANSMITTED);
        String reason = request.changeReason() == null || request.changeReason().isBlank()
            ? null : request.changeReason().trim();

        if (afterTransmission && diff.containsKey("awareAt")) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "La presa di conoscenza non è modificabile dopo la trasmissione di un documento: "
                    + "i termini e l'eventuale ritardo sono già stati calcolati su di essa"
            );
        }
        if (afterTransmission && reason == null) {
            throw new ResponseStatusException(
                HttpStatus.UNPROCESSABLE_ENTITY,
                "Motivazione obbligatoria: almeno un documento è già stato trasmesso al CSIRT Italia"
            );
        }

        // Una riga di storico per ogni campo cambiato, tutte con lo stesso momento e motivazione
        OffsetDateTime now = OffsetDateTime.now(clock);
        diff.forEach((field, values) -> changeRepository.save(new IncidentChange(
            incident, now, field, values[0], values[1], reason, afterTransmission)));

        apply(incident, request);

        // I termini di 24 e 72 ore decorrono dalla presa di conoscenza: se cambia, si ricalcolano
        // (possibile solo prima di qualsiasi trasmissione, vedi controllo sopra)
        if (diff.containsKey("awareAt")) {
            for (ObligationDocument document : documents) {
                if (document.getObligationType() == ObligationType.PRE_NOTIFICATION) {
                    document.setDueAt(incident.getAwareAt().plusHours(24));
                } else if (document.getObligationType() == ObligationType.NOTIFICATION_72H) {
                    document.setDueAt(incident.getAwareAt().plusHours(72));
                }
            }
        }

        // Se cambia un dato usato dai criteri, l'esito precedente non vale più: va rivalutato
        if (diff.keySet().stream().anyMatch(SIGNIFICANCE_FIELDS::contains)) {
            incident.setSignificant(null);
            incident.setSignificanceEvaluatedAt(null);
        }

        return IncidentResponse.fromEntity(incident);
    }

    /**
     * Controllo di coerenza fra campi: la presa di conoscenza (evidenza) non può precedere il
     * rilevamento dell'evento. In caso contrario errore 400 con il messaggio su entrambi i campi,
     * nello stesso formato della validazione dei singoli campi.
     */
    private static void checkTimeOrder(IncidentRequest request) {
        if (request.detectedAt() != null && request.awareAt() != null
                && request.awareAt().isBefore(request.detectedAt())) {
            throw new IncidentFieldException(
                "La presa di conoscenza non può precedere il rilevamento",
                Map.of(
                    "awareAt", "non può precedere il rilevamento",
                    "detectedAt", "deve precedere la presa di conoscenza"));
        }
    }

    /**
     * Storico delle modifiche ai dati dell'incidente, dalla più vecchia alla più recente.
     */
    @Transactional(readOnly = true)
    public List<IncidentChangeResponse> changes(UUID id) {
        if (!repository.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Incidente non trovato");
        }
        return changeRepository.findByIncident_IdOrderByChangedAtAscFieldNameAsc(id).stream()
            .map(IncidentChangeResponse::fromEntity)
            .toList();
    }

    /**
     * Campi usati dalla valutazione di significatività: se uno di essi cambia, l'esito va rivalutato.
     */
    private static final Set<String> SIGNIFICANCE_FIELDS = Set.of(
        "affectedService", "outageMinutes", "affectedUsers",
        "confidentialityImpact", "integrityImpact", "availabilityImpact");

    /**
     * Confronta i dati attuali con quelli richiesti e restituisce i campi cambiati:
     * nome del campo → {valore precedente, nuovo valore}. L'ordine è quello della scheda.
     */
    private static Map<String, String[]> diff(Incident incident, IncidentRequest request) {
        Map<String, String[]> diff = new LinkedHashMap<>();
        compare(diff, "title", incident.getTitle(), request.title());
        compare(diff, "description", incident.getDescription(), request.description());
        compare(diff, "affectedService", incident.getAffectedService(), request.affectedService());
        compareInstant(diff, "detectedAt", incident.getDetectedAt(), request.detectedAt());
        compareInstant(diff, "awareAt", incident.getAwareAt(), request.awareAt());
        compare(diff, "outageMinutes", incident.getOutageMinutes(), request.outageMinutes());
        compare(diff, "affectedUsers", incident.getAffectedUsers(), request.affectedUsers());
        compare(diff, "confidentialityImpact", incident.getConfidentialityImpact(), request.confidentialityImpact());
        compare(diff, "integrityImpact", incident.getIntegrityImpact(), request.integrityImpact());
        compare(diff, "availabilityImpact", incident.getAvailabilityImpact(), request.availabilityImpact());
        return diff;
    }

    /**
     * Aggiunge il campo alle differenze se il valore è cambiato.
     */
    private static void compare(Map<String, String[]> diff, String field, Object oldValue, Object newValue) {
        if (!Objects.equals(oldValue, newValue)) {
            diff.put(field, new String[] {text(oldValue), text(newValue)});
        }
    }

    /**
     * Come {@link #compare}, ma per data e ora: due istanti uguali scritti con fusi orari diversi
     * (es. 10:00Z e 11:00+01:00) non sono considerati una modifica.
     */
    private static void compareInstant(Map<String, String[]> diff, String field,
            OffsetDateTime oldValue, OffsetDateTime newValue) {
        boolean same = oldValue == null ? newValue == null
            : newValue != null && oldValue.toInstant().equals(newValue.toInstant());
        if (!same) {
            diff.put(field, new String[] {text(oldValue), text(newValue)});
        }
    }

    /**
     * Valore in forma testuale per lo storico.
     */
    private static String text(Object value) {
        return value == null ? null : value.toString();
    }

    /**
     * Copia i dati della richiesta nell'entità (usato sia in registrazione sia in modifica).
     */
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

    /**
     * Elenco di tutti gli incidenti.
     */
    @Transactional(readOnly = true)
    public List<IncidentResponse> findAll() {

        return repository.findAll()
                .stream()
                .map(IncidentResponse::fromEntity)
                .toList();
    }

    /**
     * Dettaglio di un incidente; 404 se non esiste.
     */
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
