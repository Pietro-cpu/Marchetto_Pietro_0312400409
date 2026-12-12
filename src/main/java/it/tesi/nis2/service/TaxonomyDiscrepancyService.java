package it.tesi.nis2.service;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import it.tesi.nis2.dto.TaxonomyDiscrepancyRequest;
import it.tesi.nis2.dto.TaxonomyDiscrepancyResponse;
import it.tesi.nis2.entity.MappingStatus;
import it.tesi.nis2.entity.NormativeTaxonomyEntry;
import it.tesi.nis2.entity.TaxonomyDiscrepancy;
import it.tesi.nis2.repository.NormativeTaxonomyCategoryRepository;
import it.tesi.nis2.repository.NormativeTaxonomyEntryRepository;
import it.tesi.nis2.repository.NormativeTaxonomyVersionRepository;
import it.tesi.nis2.repository.TaxonomyDiscrepancyRepository;

@Service
public class TaxonomyDiscrepancyService {

    private final NormativeTaxonomyVersionRepository versionRepository;
    private final NormativeTaxonomyCategoryRepository categoryRepository;
    private final NormativeTaxonomyEntryRepository entryRepository;
    private final TaxonomyDiscrepancyRepository discrepancyRepository;

    public TaxonomyDiscrepancyService(
            NormativeTaxonomyVersionRepository versionRepository,
            NormativeTaxonomyCategoryRepository categoryRepository,
            NormativeTaxonomyEntryRepository entryRepository,
            TaxonomyDiscrepancyRepository discrepancyRepository) {

        this.versionRepository = versionRepository;
        this.categoryRepository = categoryRepository;
        this.entryRepository = entryRepository;
        this.discrepancyRepository = discrepancyRepository;
    }

    @Transactional
    public int initialize(String taxonomyId) {

        var version = versionRepository.findByTaxonomyId(taxonomyId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Tassonomia non trovata"
            ));

        var categories =
            categoryRepository.findByTaxonomyVersion_IdOrderBySortOrder(
                version.getId()
            );

        int created = 0;

        for (var category : categories) {

            List<NormativeTaxonomyEntry> entries =
                entryRepository.findByCategory_IdOrderBySortOrder(
                    category.getId()
                );

            for (var entry : entries) {

                if (discrepancyRepository
                        .findByEntry_Id(entry.getId()).isPresent()) {
                    continue;
                }

                TaxonomyDiscrepancy discrepancy =
                    new TaxonomyDiscrepancy();

                discrepancy.setEntry(entry);
                discrepancy.setSourceReference(
                    version.getSourceDocument() + " - " + version.getAnnex()
                );
                discrepancy.setMappingStatus(MappingStatus.NOT_MAPPED);
                discrepancy.setModelElement(null);
                discrepancy.setAdaptation(
                    "Nessun adattamento implementato al momento."
                );
                discrepancy.setRationale(
                    "Voce normativa censita separatamente. "
                    + "Il modello applicativo corrente non dispone ancora "
                    + "di una corrispondenza diretta verificata."
                );

                discrepancyRepository.save(discrepancy);
                created++;
            }
        }

        return created;
    }

    @Transactional(readOnly = true)
    public List<TaxonomyDiscrepancyResponse> findAll(String taxonomyId) {

        var version = versionRepository.findByTaxonomyId(taxonomyId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Tassonomia non trovata"
            ));

        var categories =
            categoryRepository.findByTaxonomyVersion_IdOrderBySortOrder(
                version.getId()
            );

        List<TaxonomyDiscrepancyResponse> result = new ArrayList<>();

        for (var category : categories) {

            var entries =
                entryRepository.findByCategory_IdOrderBySortOrder(
                    category.getId()
                );

            for (var entry : entries) {
                discrepancyRepository.findByEntry_Id(entry.getId())
                    .ifPresent(discrepancy ->
                        result.add(
                            TaxonomyDiscrepancyResponse.fromEntity(discrepancy)
                        )
                    );
            }
        }

        return result;
    }

    @Transactional
    public TaxonomyDiscrepancyResponse update(
            UUID discrepancyId,
            TaxonomyDiscrepancyRequest request) {

        var discrepancy = discrepancyRepository.findById(discrepancyId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Discrepanza non trovata"
            ));

        discrepancy.setMappingStatus(request.mappingStatus());
        discrepancy.setModelElement(request.modelElement());
        discrepancy.setAdaptation(request.adaptation());
        discrepancy.setRationale(request.rationale());

        return TaxonomyDiscrepancyResponse.fromEntity(
            discrepancyRepository.save(discrepancy)
        );
    }
}