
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

    public List<TaxonomyEntryResponse> getEntries(UUID predicateId) {
        return entryRepository.findByPredicateId(predicateId)
            .stream()
            .map(TaxonomyEntryResponse::fromEntity)
            .toList();
    }
}
