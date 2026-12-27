-- Query di conteggio delle categorie e sottocategorie caricate.
-- Il risultato va riportato in relazione e confrontato con i documenti
-- ufficiali allegati (vedi docs/tassonomia.md).

-- Tassonomie normative: categorie e voci per versione
SELECT v.taxonomy_id,
       v.acquired_at,
       COUNT(DISTINCT c.id) AS categorie,
       COUNT(e.id)          AS voci
FROM normative_taxonomy_versions v
JOIN normative_taxonomy_categories c ON c.taxonomy_version_id = v.id
JOIN normative_taxonomy_entries e    ON e.category_id = c.id
GROUP BY v.taxonomy_id, v.acquired_at
ORDER BY v.taxonomy_id;

-- Tassonomia cyber ACN (MISP): predicati e valori per versione
SELECT tv.namespace,
       tv.source_version,
       COUNT(DISTINCT p.id) AS predicati,
       COUNT(e.id)          AS valori
FROM taxonomy_versions tv
JOIN taxonomy_predicates p ON p.taxonomy_version_id = tv.id
JOIN taxonomy_entries e    ON e.predicate_id = p.id
GROUP BY tv.namespace, tv.source_version;
