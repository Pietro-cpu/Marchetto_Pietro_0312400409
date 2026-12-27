package it.tesi.nis2.service;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import it.tesi.nis2.config.ClassificationPolicy;
import it.tesi.nis2.dto.NormativeTaxonomyDetailResponse;
import it.tesi.nis2.dto.NormativeTaxonomyDetailResponse.CategoryResponse;
import it.tesi.nis2.dto.NormativeTaxonomyDetailResponse.EntryResponse;
import it.tesi.nis2.dto.NormativeTaxonomySummaryResponse;
import it.tesi.nis2.entity.NormativeTaxonomyCategory;
import it.tesi.nis2.entity.NormativeTaxonomyEntry;
import it.tesi.nis2.entity.NormativeTaxonomyVersion;
import it.tesi.nis2.repository.NormativeTaxonomyCategoryRepository;
import it.tesi.nis2.repository.NormativeTaxonomyEntryRepository;
import it.tesi.nis2.repository.NormativeTaxonomyVersionRepository;

/**
 * Consultazione delle tassonomie normative caricate (in sola lettura).
 */
@Service
@Transactional(readOnly = true)
public class NormativeTaxonomyQueryService {

    private final NormativeTaxonomyVersionRepository versionRepository;
    private final NormativeTaxonomyCategoryRepository categoryRepository;
    private final NormativeTaxonomyEntryRepository entryRepository;
    private final ClassificationPolicy policy;

    public NormativeTaxonomyQueryService(
            NormativeTaxonomyVersionRepository versionRepository,
            NormativeTaxonomyCategoryRepository categoryRepository,
            NormativeTaxonomyEntryRepository entryRepository,
            ClassificationPolicy policy) {

        this.policy = policy;

        this.versionRepository = versionRepository;
        this.categoryRepository = categoryRepository;
        this.entryRepository = entryRepository;
    }

    /**
     * Elenco delle versioni caricate, con l'indicazione di quelle ammesse per la classificazione.
     */
    public List<NormativeTaxonomySummaryResponse> findAll() {

        return versionRepository.findAll()
                .stream()
                .map(version -> new NormativeTaxonomySummaryResponse(
                        version.getTaxonomyId(),
                        version.getTitle(),
                        version.getSourceDocument(),
                        version.getEffectiveDate(),
                        version.getAcquiredAt(),
                        policy.isAllowed(version.getTaxonomyId())
                ))
                .toList();
    }

    /**
     * Una versione con categorie e voci nell'ordine del documento ufficiale. A ogni voce è affiancata
     * la descrizione breve non ufficiale, se disponibile. 404 se la versione non esiste.
     */
    public NormativeTaxonomyDetailResponse findByTaxonomyId(String taxonomyId) {

        NormativeTaxonomyVersion version = versionRepository
                .findByTaxonomyId(taxonomyId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Tassonomia non trovata: " + taxonomyId
                ));

        List<NormativeTaxonomyCategory> categories =
                categoryRepository.findByTaxonomyVersion_IdOrderBySortOrder(
                        version.getId()
                );

        List<CategoryResponse> categoryResponses = categories.stream()
                .map(category -> {

                    List<NormativeTaxonomyEntry> entries =
                            entryRepository.findByCategory_IdOrderBySortOrder(
                                    category.getId()
                            );

                    List<EntryResponse> entryResponses = entries.stream()
                            .map(entry -> new EntryResponse(
                                    entry.getEntryCode(),
                                    entry.getDescription(),
                                    entry.getSortOrder(),
                                    policy.summary(version.getTaxonomyId(), entry.getEntryCode())
                            ))
                            .toList();

                    return new CategoryResponse(
                            category.getCategoryCode(),
                            category.getName(),
                            category.getSortOrder(),
                            entryResponses
                    );
                })
                .toList();

        int entriesCount = categoryResponses.stream()
                .mapToInt(category -> category.entries().size())
                .sum();

        return new NormativeTaxonomyDetailResponse(
                version.getTaxonomyId(),
                version.getTitle(),
                version.getSourceDocument(),
                version.getPublication(),
                version.getEffectiveDate(),
                version.getAnnex(),
                version.getSourceUrl(),
                version.getAcquiredAt(),
                categoryResponses.size(),
                entriesCount,
                categoryResponses
        );
    }

    /**
     * Solo le categorie (con le voci) di una versione.
     */
    public List<CategoryResponse> findCategories(String taxonomyId) {
        return findByTaxonomyId(taxonomyId).categories();
    }

    /**
     * Conteggio eseguito con query aggregate sul database (COUNT), non
     * contando gli oggetti in memoria: è il valore da confrontare con il
     * documento ufficiale allegato.
     */
    public TaxonomyCountsResponse getCounts(String taxonomyId) {

        NormativeTaxonomyVersion version = versionRepository
                .findByTaxonomyId(taxonomyId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Tassonomia non trovata: " + taxonomyId
                ));

        return new TaxonomyCountsResponse(
                version.getTaxonomyId(),
                categoryRepository.countCategories(taxonomyId),
                entryRepository.countEntries(taxonomyId),
                version.getAcquiredAt(),
                version.getSourceSha256()
        );
    }

    /**
     * Esito della query di conteggio: numero di categorie e voci, data di acquisizione e impronta
     * del file sorgente.
     */
    public record TaxonomyCountsResponse(
            String taxonomyId,
            long categoriesCount,
            long entriesCount,
            java.time.LocalDate acquiredAt,
            String sourceSha256
    ) {}
}