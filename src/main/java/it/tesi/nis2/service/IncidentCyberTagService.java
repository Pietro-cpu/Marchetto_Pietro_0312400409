package it.tesi.nis2.service;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import it.tesi.nis2.dto.CyberCatalogResponse;
import it.tesi.nis2.dto.CyberTagResponse;
import it.tesi.nis2.entity.Incident;
import it.tesi.nis2.entity.IncidentCyberTag;
import it.tesi.nis2.entity.IncidentStatus;
import it.tesi.nis2.entity.TaxonomyEntry;
import it.tesi.nis2.entity.TaxonomyVersion;
import it.tesi.nis2.repository.IncidentCyberTagRepository;
import it.tesi.nis2.repository.IncidentRepository;
import it.tesi.nis2.repository.TaxonomyEntryRepository;
import it.tesi.nis2.repository.TaxonomyPredicateRepository;
import it.tesi.nis2.repository.TaxonomyVersionRepository;

/**
 * Caratterizzazione facoltativa dell'incidente con la Tassonomia Cyber ACN.
 * Non sostituisce la classificazione normativa: la integra con attributi
 * descrittivi (tipo di minaccia, impatto, causa, asset coinvolti...).
 */
@Service
public class IncidentCyberTagService {

    private final IncidentRepository incidentRepository;
    private final IncidentCyberTagRepository tagRepository;
    private final TaxonomyVersionRepository versionRepository;
    private final TaxonomyPredicateRepository predicateRepository;
    private final TaxonomyEntryRepository entryRepository;
    private final Clock clock;

    public IncidentCyberTagService(IncidentRepository incidentRepository,
            IncidentCyberTagRepository tagRepository,
            TaxonomyVersionRepository versionRepository,
            TaxonomyPredicateRepository predicateRepository,
            TaxonomyEntryRepository entryRepository,
            Clock clock) {
        this.incidentRepository = incidentRepository;
        this.tagRepository = tagRepository;
        this.versionRepository = versionRepository;
        this.predicateRepository = predicateRepository;
        this.entryRepository = entryRepository;
        this.clock = clock;
    }

    /**
     * Catalogo dell'ultima versione caricata della TC-ACN, con predicati e valori in ordine alfabetico.
     */
    @Transactional(readOnly = true)
    public CyberCatalogResponse catalog() {

        TaxonomyVersion version = versionRepository.findAll().stream()
            .max(Comparator.comparing(TaxonomyVersion::getImportedAt))
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Tassonomia Cyber ACN non caricata"));

        List<CyberCatalogResponse.Predicate> predicates = predicateRepository
            .findByTaxonomyVersionId(version.getId()).stream()
            .map(p -> new CyberCatalogResponse.Predicate(p.getValue(), p.getExpanded(),
                entryRepository.findByPredicateId(p.getId()).stream()
                    .sorted(Comparator.comparing(TaxonomyEntry::getExpanded, String.CASE_INSENSITIVE_ORDER))
                    .map(e -> new CyberCatalogResponse.Entry(e.getId(), e.getValue(),
                        e.getExpanded(), e.getDescription()))
                    .toList()))
            .sorted(Comparator.comparing(CyberCatalogResponse.Predicate::label, String.CASE_INSENSITIVE_ORDER))
            .toList();

        return new CyberCatalogResponse(version.getId(), version.getNamespace(),
            version.getSourceVersion(), version.getSourceUrl(), predicates);
    }

    /**
     * Attributi TC-ACN dell'incidente.
     */
    @Transactional(readOnly = true)
    public List<CyberTagResponse> tags(UUID incidentId) {
        incident(incidentId);
        return tagRepository.findByIncident_IdOrderByTaggedAtAsc(incidentId).stream()
            .map(CyberTagResponse::fromEntity)
            .toList();
    }

    /**
     * Sostituisce l'insieme degli attributi dell'incidente con quello richiesto: rimuove quelli non
     * più presenti e aggiunge i nuovi, mentre quelli già presenti mantengono la data originale.
     * Non ammesso per un incidente chiuso (409); un valore inesistente è rifiutato (422).
     */
    @Transactional
    public List<CyberTagResponse> replace(UUID incidentId, List<UUID> entryIds) {

        Incident incident = incident(incidentId);
        if (incident.getStatus() == IncidentStatus.CLOSED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                "L'incidente è chiuso: la caratterizzazione non è più modificabile");
        }

        Set<UUID> wanted = new LinkedHashSet<>(entryIds);
        List<IncidentCyberTag> current = tagRepository.findByIncident_IdOrderByTaggedAtAsc(incidentId);

        current.stream()
            .filter(tag -> !wanted.contains(tag.getEntry().getId()))
            .forEach(tagRepository::delete);

        Set<UUID> present = new LinkedHashSet<>();
        current.forEach(tag -> present.add(tag.getEntry().getId()));

        OffsetDateTime now = OffsetDateTime.now(clock);
        for (UUID entryId : wanted) {
            if (present.contains(entryId)) continue;
            TaxonomyEntry entry = entryRepository.findById(entryId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY,
                    "Valore inesistente nella Tassonomia Cyber ACN: " + entryId));
            tagRepository.save(new IncidentCyberTag(incident, entry, now));
        }
        tagRepository.flush();

        return tags(incidentId);
    }

    /**
     * Attributi dell'incidente in forma di machinetag MISP (es. {@code acn:impact="..."}), uno per
     * riga: è il valore del campo facoltativo "Caratterizzazione Tassonomia Cyber ACN" dei documenti.
     */
    @Transactional(readOnly = true)
    public String machineTags(UUID incidentId) {
        List<String> tags = tagRepository.findByIncident_IdOrderByTaggedAtAsc(incidentId).stream()
            .map(IncidentCyberTag::machineTag)
            .toList();
        return tags.isEmpty() ? null : String.join("\n", tags);
    }

    /**
     * Carica l'incidente o restituisce 404.
     */
    private Incident incident(UUID incidentId) {
        return incidentRepository.findById(incidentId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Incidente non trovato"));
    }
}
