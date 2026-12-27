
package it.tesi.nis2.dto;

/**
 * Esito dell'importazione di un file di tassonomia: versione, numero di categorie e voci
 * importate, e un messaggio (es. "già presente" o avviso di file modificato).
 */
public record NormativeTaxonomyImportResponse(
    String taxonomyId,
    int categoriesImported,
    int entriesImported,
    boolean alreadyImported,
    String message
) {}
