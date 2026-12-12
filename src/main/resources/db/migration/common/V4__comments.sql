-- =====================================================================
-- V4 - Commenti di tabelle e colonne.
-- Sono la fonte del data dictionary (docs/data-dictionary.md), generato
-- dai metadati del database da DataDictionaryTest.
-- =====================================================================

COMMENT ON TABLE significance_rules IS 'Criteri di significatività per servizio critico: condizione di attivazione del flusso di notifica';
COMMENT ON COLUMN significance_rules.id IS 'Identificativo della regola';
COMMENT ON COLUMN significance_rules.affected_service IS 'Servizio critico a cui si applica la regola (CUP, SISTEMI_CLINICI, IAM)';
COMMENT ON COLUMN significance_rules.outage_threshold_minutes IS 'Durata minima dell''interruzione (minuti) che rende l''incidente significativo';
COMMENT ON COLUMN significance_rules.affected_users_threshold IS 'Numero minimo di utenti impattati che rende l''incidente significativo';
COMMENT ON COLUMN significance_rules.confidentiality_breach_significant IS 'Se vero, qualsiasi perdita di riservatezza rende l''incidente significativo';
COMMENT ON COLUMN significance_rules.active IS 'Regola in vigore; se falsa la valutazione viene rifiutata';

COMMENT ON TABLE incidents IS 'Incidenti registrati dall''operatore';
COMMENT ON COLUMN incidents.id IS 'Identificativo dell''incidente';
COMMENT ON COLUMN incidents.title IS 'Titolo sintetico';
COMMENT ON COLUMN incidents.description IS 'Descrizione dell''evento';
COMMENT ON COLUMN incidents.affected_service IS 'Servizio critico coinvolto';
COMMENT ON COLUMN incidents.detected_at IS 'Momento di rilevamento dell''evento';
COMMENT ON COLUMN incidents.aware_at IS 'Momento di presa di conoscenza: decorrenza dei termini di 24 e 72 ore';
COMMENT ON COLUMN incidents.outage_minutes IS 'Durata dell''interruzione del servizio in minuti';
COMMENT ON COLUMN incidents.affected_users IS 'Numero di utenti impattati';
COMMENT ON COLUMN incidents.confidentiality_impact IS 'Impatto sulla riservatezza (null = non valutato)';
COMMENT ON COLUMN incidents.integrity_impact IS 'Impatto sull''integrità (null = non valutato)';
COMMENT ON COLUMN incidents.availability_impact IS 'Impatto sulla disponibilità (null = non valutato)';
COMMENT ON COLUMN incidents.status IS 'Stato: OPEN, UNDER_ASSESSMENT (flusso di notifica attivo), CLOSED';
COMMENT ON COLUMN incidents.significant IS 'Esito dell''ultima valutazione di significatività (null = da valutare)';
COMMENT ON COLUMN incidents.significance_evaluated_at IS 'Momento dell''ultima valutazione di significatività';
COMMENT ON COLUMN incidents.created_at IS 'Momento di registrazione';

COMMENT ON TABLE normative_taxonomy_versions IS 'Versioni delle tassonomie normative caricate dai file dati';
COMMENT ON COLUMN normative_taxonomy_versions.id IS 'Identificativo tecnico della versione';
COMMENT ON COLUMN normative_taxonomy_versions.taxonomy_id IS 'Identificativo univoco della versione di tassonomia (es. NIS-ESSENZIALI-2025)';
COMMENT ON COLUMN normative_taxonomy_versions.title IS 'Titolo della tassonomia';
COMMENT ON COLUMN normative_taxonomy_versions.source_document IS 'Atto normativo di origine';
COMMENT ON COLUMN normative_taxonomy_versions.publication IS 'Estremi di pubblicazione';
COMMENT ON COLUMN normative_taxonomy_versions.effective_date IS 'Data di applicabilità';
COMMENT ON COLUMN normative_taxonomy_versions.annex IS 'Allegato o tabella di riferimento';
COMMENT ON COLUMN normative_taxonomy_versions.source_url IS 'URL del documento ufficiale';
COMMENT ON COLUMN normative_taxonomy_versions.acquired_at IS 'Data di acquisizione della copia';
COMMENT ON COLUMN normative_taxonomy_versions.source_sha256 IS 'SHA-256 del file dati importato';
COMMENT ON COLUMN normative_taxonomy_versions.imported_at IS 'Momento dell''importazione';

COMMENT ON TABLE normative_taxonomy_categories IS 'Categorie di una versione di tassonomia normativa';
COMMENT ON COLUMN normative_taxonomy_categories.id IS 'Identificativo della categoria';
COMMENT ON COLUMN normative_taxonomy_categories.taxonomy_version_id IS 'Versione di tassonomia di appartenenza';
COMMENT ON COLUMN normative_taxonomy_categories.category_code IS 'Codice della categoria';
COMMENT ON COLUMN normative_taxonomy_categories.name IS 'Denominazione della categoria';
COMMENT ON COLUMN normative_taxonomy_categories.sort_order IS 'Ordine di presentazione';

COMMENT ON TABLE normative_taxonomy_entries IS 'Voci (sottocategorie) assegnabili come classificazione dell''incidente';
COMMENT ON COLUMN normative_taxonomy_entries.id IS 'Identificativo della voce';
COMMENT ON COLUMN normative_taxonomy_entries.category_id IS 'Categoria di appartenenza';
COMMENT ON COLUMN normative_taxonomy_entries.entry_code IS 'Codice della voce (es. IS-1, ICP-A-1)';
COMMENT ON COLUMN normative_taxonomy_entries.description IS 'Testo ufficiale della voce';
COMMENT ON COLUMN normative_taxonomy_entries.sort_order IS 'Ordine di presentazione';

COMMENT ON TABLE taxonomy_discrepancies IS 'Tabella delle discrepanze fra voci ufficiali e modello applicativo';
COMMENT ON COLUMN taxonomy_discrepancies.id IS 'Identificativo della discrepanza';
COMMENT ON COLUMN taxonomy_discrepancies.entry_id IS 'Voce ufficiale a cui si riferisce';
COMMENT ON COLUMN taxonomy_discrepancies.source_reference IS 'Riferimento alla fonte ufficiale';
COMMENT ON COLUMN taxonomy_discrepancies.mapping_status IS 'Esito della mappatura: DIRECT, PARTIAL, NOT_MAPPED';
COMMENT ON COLUMN taxonomy_discrepancies.model_element IS 'Elemento del modello applicativo corrispondente';
COMMENT ON COLUMN taxonomy_discrepancies.adaptation IS 'Adattamento adottato';
COMMENT ON COLUMN taxonomy_discrepancies.rationale IS 'Motivazione dell''adattamento';
COMMENT ON COLUMN taxonomy_discrepancies.created_at IS 'Momento di creazione';
COMMENT ON COLUMN taxonomy_discrepancies.updated_at IS 'Momento dell''ultima modifica';

COMMENT ON TABLE taxonomy_versions IS 'Versioni della tassonomia cyber ACN in formato MISP machinetag';
COMMENT ON COLUMN taxonomy_versions.id IS 'Identificativo della versione';
COMMENT ON COLUMN taxonomy_versions.namespace IS 'Namespace MISP (acn)';
COMMENT ON COLUMN taxonomy_versions.description IS 'Descrizione della tassonomia';
COMMENT ON COLUMN taxonomy_versions.source_version IS 'Numero di versione dichiarato dal file sorgente';
COMMENT ON COLUMN taxonomy_versions.source_url IS 'URL del file sorgente';
COMMENT ON COLUMN taxonomy_versions.acquired_at IS 'Data di acquisizione della copia';
COMMENT ON COLUMN taxonomy_versions.imported_at IS 'Momento dell''importazione';
COMMENT ON COLUMN taxonomy_versions.checksum IS 'SHA-256 del file sorgente';

COMMENT ON TABLE taxonomy_predicates IS 'Predicati (categorie) della tassonomia cyber ACN';
COMMENT ON COLUMN taxonomy_predicates.id IS 'Identificativo del predicato';
COMMENT ON COLUMN taxonomy_predicates.taxonomy_version_id IS 'Versione di appartenenza';
COMMENT ON COLUMN taxonomy_predicates.value IS 'Valore macchina del predicato';
COMMENT ON COLUMN taxonomy_predicates.expanded IS 'Denominazione estesa';
COMMENT ON COLUMN taxonomy_predicates.external_uuid IS 'UUID del predicato nel file sorgente';

COMMENT ON TABLE taxonomy_entries IS 'Valori (sottocategorie) della tassonomia cyber ACN';
COMMENT ON COLUMN taxonomy_entries.id IS 'Identificativo del valore';
COMMENT ON COLUMN taxonomy_entries.predicate_id IS 'Predicato di appartenenza';
COMMENT ON COLUMN taxonomy_entries.value IS 'Valore macchina';
COMMENT ON COLUMN taxonomy_entries.expanded IS 'Denominazione estesa';
COMMENT ON COLUMN taxonomy_entries.description IS 'Descrizione';
COMMENT ON COLUMN taxonomy_entries.colour IS 'Colore suggerito dal file sorgente';
COMMENT ON COLUMN taxonomy_entries.external_uuid IS 'UUID del valore nel file sorgente';

COMMENT ON TABLE incident_classifications IS 'Classificazione corrente dell''incidente (una per incidente)';
COMMENT ON COLUMN incident_classifications.id IS 'Identificativo della classificazione';
COMMENT ON COLUMN incident_classifications.incident_id IS 'Incidente classificato';
COMMENT ON COLUMN incident_classifications.taxonomy_id IS 'Versione di tassonomia utilizzata';
COMMENT ON COLUMN incident_classifications.entry_code IS 'Codice della voce assegnata';
COMMENT ON COLUMN incident_classifications.description_snapshot IS 'Testo della voce copiato dalla tassonomia al momento della classificazione';
COMMENT ON COLUMN incident_classifications.classified_at IS 'Momento dell''ultima (ri)classificazione';

COMMENT ON TABLE obligation_documents IS 'Adempimenti di notifica di un incidente: pre-notifica, notifica 72h, relazione finale';
COMMENT ON COLUMN obligation_documents.id IS 'Identificativo del documento';
COMMENT ON COLUMN obligation_documents.incident_id IS 'Incidente di riferimento';
COMMENT ON COLUMN obligation_documents.obligation_type IS 'Tipo di adempimento: PRE_NOTIFICATION, NOTIFICATION_72H, FINAL_REPORT';
COMMENT ON COLUMN obligation_documents.status IS 'Stato: DRAFT, FINALIZED, TRANSMITTED';
COMMENT ON COLUMN obligation_documents.due_at IS 'Termine di trasmissione';
COMMENT ON COLUMN obligation_documents.transmitted_at IS 'Momento della trasmissione registrata';
COMMENT ON COLUMN obligation_documents.latest_version_number IS 'Numero dell''ultima versione salvata';
COMMENT ON COLUMN obligation_documents.finalized_version_id IS 'Versione congelata alla finalizzazione';
COMMENT ON COLUMN obligation_documents.transmitted_version_id IS 'Versione trasmessa al CSIRT Italia';
COMMENT ON COLUMN obligation_documents.transmitted_late IS 'Vero se trasmesso oltre il termine';

COMMENT ON TABLE obligation_document_versions IS 'Versioni immutabili (append-only) dei documenti di adempimento';
COMMENT ON COLUMN obligation_document_versions.id IS 'Identificativo della versione';
COMMENT ON COLUMN obligation_document_versions.document_id IS 'Documento di appartenenza';
COMMENT ON COLUMN obligation_document_versions.version_number IS 'Numero progressivo della versione nel documento';
COMMENT ON COLUMN obligation_document_versions.content IS 'Contenuto completo del documento in JSON';
COMMENT ON COLUMN obligation_document_versions.content_sha256 IS 'SHA-256 del contenuto, per la verifica di integrità';
COMMENT ON COLUMN obligation_document_versions.finalized IS 'Vero per la versione prodotta dalla finalizzazione';
COMMENT ON COLUMN obligation_document_versions.created_at IS 'Momento di creazione della versione';

COMMENT ON TABLE incident_reclassifications IS 'Storico append-only delle riclassificazioni dell''incidente';
COMMENT ON COLUMN incident_reclassifications.id IS 'Identificativo dell''evento';
COMMENT ON COLUMN incident_reclassifications.incident_id IS 'Incidente riclassificato';
COMMENT ON COLUMN incident_reclassifications.previous_taxonomy_id IS 'Tassonomia della classificazione precedente';
COMMENT ON COLUMN incident_reclassifications.previous_entry_code IS 'Voce della classificazione precedente';
COMMENT ON COLUMN incident_reclassifications.previous_description IS 'Testo della voce precedente';
COMMENT ON COLUMN incident_reclassifications.new_taxonomy_id IS 'Tassonomia della nuova classificazione';
COMMENT ON COLUMN incident_reclassifications.new_entry_code IS 'Voce della nuova classificazione';
COMMENT ON COLUMN incident_reclassifications.new_description IS 'Testo della nuova voce';
COMMENT ON COLUMN incident_reclassifications.reason IS 'Motivazione del cambiamento';
COMMENT ON COLUMN incident_reclassifications.reclassified_at IS 'Momento del cambiamento';
COMMENT ON COLUMN incident_reclassifications.after_notification_transmitted IS 'Vero se avvenuta dopo la trasmissione della notifica 72h';
COMMENT ON COLUMN incident_reclassifications.notification_version_id IS 'Versione della notifica 72h già trasmessa al momento del cambiamento';
COMMENT ON COLUMN incident_reclassifications.final_report_version_id IS 'Versione della relazione finale che espone il cambiamento';
