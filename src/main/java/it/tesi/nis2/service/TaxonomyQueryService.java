
package it.tesi.nis2.service;

import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;

import it.tesi.nis2.dto.*;
import it.tesi.nis2.repository.*;

@Service
public class TaxonomyQueryService {

    private final TaxonomyVersionRepository versionRepository;
    private final TaxonomyPredicateRepository predicateRepository;
    private final TaxonomyEntryRepository entryRepository;

    public TaxonomyQueryService(
            TaxonomyVersionRepository versionRepository,
            TaxonomyPredicateRepository predicateRepository,
            TaxonomyEntryRepository entryRepository) {

        this.versionRepository = versionRepository;
        this.predicateRepository = predicateRepository;
        this.entryRepository = entryRepository;
    }

    public List<TaxonomyVersionResponse> getVersions() {
        return versionRepository.findAll().stream()
            .map(TaxonomyVersionResponse::fromEntity)
            .toList();
    }

    public List<TaxonomyPredicateResponse> getPredicates(UUID versionId) {
        return predicateRepository.findByTaxonomyVersionId(versionId)
            .stream()
            .map(TaxonomyPredicateResponse::fromEntity)
            .toList();
    }

    public record TaxonomyCountsResponse(
        UUID versionId, String namespace, Integer sourceVersion,
        long predicatesCount, long entriesCount, String checksum) {}

    public TaxonomyCountsResponse getCounts(UUID versionId) {
        var version = versionRepository.findById(versionId)
            .orElseThrow(() -> new org.springframework.web.server.ResponseStatusException(
                org.springframework.http.HttpStatus.NOT_FOUND, "Versione non trovata"));
        return new TaxonomyCountsResponse(
            version.getId(), version.getNamespace(), version.getSourceVersion(),
            predicateRepository.countByVersion(versionId),
            entryRepository.countByVersion(versionId),
            version.getChecksum());
    }

    public List<TaxonomyEntryResponse> getEntries(UUID predicateId) {
        return entryRepository.findByPredicateId(predicateId)
            .stream()
            .map(TaxonomyEntryResponse::fromEntity)
            .toList();
    }
}
