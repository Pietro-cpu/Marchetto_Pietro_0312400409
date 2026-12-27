# Data dictionary

> Generato dai metadati del database dopo l'applicazione delle migrazioni Flyway
> (`SchemaDocumentationTest`): non modificare a mano. Le descrizioni provengono
> dai commenti SQL delle migrazioni `V4__comments.sql`, `V5__soglie_percentuali.sql`, `V6__laboratorio_analisi.sql`, `V7__incident_changes.sql` e `V9__incident_cyber_tags.sql`.

Tabelle: 15

## `incident_changes`

Storico append-only delle modifiche ai dati della scheda incidente

| Colonna | Tipo | Null | Chiave | Descrizione |
|---|---|:-:|---|---|
| `id` | uuid | no | PK | Identificativo della modifica |
| `incident_id` | uuid | no | FK → incidents | Incidente modificato |
| `changed_at` | timestamptz | no |  | Momento della modifica |
| `field_name` | varchar(60) | no |  | Campo della scheda modificato (nome della proprietà) |
| `old_value` | varchar(3000) | sì |  | Valore prima della modifica (testo; vuoto se non valorizzato) |
| `new_value` | varchar(3000) | sì |  | Valore dopo la modifica (testo; vuoto se non valorizzato) |
| `reason` | varchar(2000) | sì |  | Motivazione della modifica; obbligatoria se almeno un documento è già stato trasmesso |
| `after_transmission` | boolean | no |  | Vero se la modifica è avvenuta dopo la trasmissione di almeno un documento |

## `incident_classifications`

Classificazione corrente dell'incidente (una per incidente)

| Colonna | Tipo | Null | Chiave | Descrizione |
|---|---|:-:|---|---|
| `id` | uuid | no | PK | Identificativo della classificazione |
| `incident_id` | uuid | no | FK → incidents | Incidente classificato |
| `taxonomy_id` | varchar(255) | no |  | Versione di tassonomia utilizzata |
| `entry_code` | varchar(255) | no |  | Codice della voce assegnata |
| `description_snapshot` | text | sì |  | Testo della voce copiato dalla tassonomia al momento della classificazione |
| `classified_at` | timestamptz | no |  | Momento dell'ultima (ri)classificazione |

## `incident_cyber_tags`

Attributi facoltativi della Tassonomia Cyber ACN associati all'incidente

| Colonna | Tipo | Null | Chiave | Descrizione |
|---|---|:-:|---|---|
| `id` | uuid | no | PK | Identificativo dell'associazione |
| `incident_id` | uuid | no | FK → incidents | Incidente caratterizzato |
| `taxonomy_entry_id` | uuid | no | FK → taxonomy_entries | Valore della TC-ACN (predicato e valore, tabella taxonomy_entries) |
| `tagged_at` | timestamptz | no |  | Momento in cui l'attributo è stato associato |

## `incident_reclassifications`

Storico append-only delle riclassificazioni dell'incidente

| Colonna | Tipo | Null | Chiave | Descrizione |
|---|---|:-:|---|---|
| `id` | uuid | no | PK | Identificativo dell'evento |
| `incident_id` | uuid | no | FK → incidents | Incidente riclassificato |
| `previous_taxonomy_id` | varchar(255) | no |  | Tassonomia della classificazione precedente |
| `previous_entry_code` | varchar(255) | no |  | Voce della classificazione precedente |
| `previous_description` | text | sì |  | Testo della voce precedente |
| `new_taxonomy_id` | varchar(255) | no |  | Tassonomia della nuova classificazione |
| `new_entry_code` | varchar(255) | no |  | Voce della nuova classificazione |
| `new_description` | text | sì |  | Testo della nuova voce |
| `reason` | text | no |  | Motivazione del cambiamento |
| `reclassified_at` | timestamptz | no |  | Momento del cambiamento |
| `after_notification_transmitted` | boolean | no |  | Vero se avvenuta dopo la trasmissione della notifica 72h |
| `notification_version_id` | uuid | sì | FK → obligation_document_versions | Versione della notifica 72h già trasmessa al momento del cambiamento |
| `final_report_version_id` | uuid | sì | FK → obligation_document_versions | Versione della relazione finale che espone il cambiamento |

## `incidents`

Incidenti registrati dall'operatore

| Colonna | Tipo | Null | Chiave | Descrizione |
|---|---|:-:|---|---|
| `id` | uuid | no | PK | Identificativo dell'incidente |
| `title` | varchar(150) | no |  | Titolo sintetico |
| `description` | varchar(3000) | no |  | Descrizione dell'evento |
| `affected_service` | varchar(40) | no |  | Servizio critico coinvolto |
| `detected_at` | timestamptz | no |  | Momento di rilevamento dell'evento |
| `aware_at` | timestamptz | no |  | Momento di presa di conoscenza: decorrenza dei termini di 24 e 72 ore |
| `outage_minutes` | integer | sì |  | Durata dell'interruzione del servizio in minuti |
| `affected_users` | integer | no |  | Numero di utenti impattati |
| `confidentiality_impact` | boolean | sì |  | Impatto sulla riservatezza (null = non valutato) |
| `integrity_impact` | boolean | sì |  | Impatto sull'integrità (null = non valutato) |
| `availability_impact` | boolean | sì |  | Impatto sulla disponibilità (null = non valutato) |
| `status` | varchar(30) | no |  | Stato: OPEN, UNDER_ASSESSMENT (flusso di notifica attivo), CLOSED |
| `significant` | boolean | sì |  | Esito dell'ultima valutazione di significatività (null = da valutare) |
| `significance_evaluated_at` | timestamptz | sì |  | Momento dell'ultima valutazione di significatività |
| `created_at` | timestamptz | no |  | Momento di registrazione |

## `normative_taxonomy_categories`

Categorie di una versione di tassonomia normativa

| Colonna | Tipo | Null | Chiave | Descrizione |
|---|---|:-:|---|---|
| `id` | uuid | no | PK | Identificativo della categoria |
| `taxonomy_version_id` | uuid | no | FK → normative_taxonomy_versions | Versione di tassonomia di appartenenza |
| `category_code` | varchar(255) | no |  | Codice della categoria |
| `name` | varchar(300) | no |  | Denominazione della categoria |
| `sort_order` | integer | sì |  | Ordine di presentazione |

## `normative_taxonomy_entries`

Voci (sottocategorie) assegnabili come classificazione dell'incidente

| Colonna | Tipo | Null | Chiave | Descrizione |
|---|---|:-:|---|---|
| `id` | uuid | no | PK | Identificativo della voce |
| `category_id` | uuid | no | FK → normative_taxonomy_categories | Categoria di appartenenza |
| `entry_code` | varchar(255) | no |  | Codice della voce (es. IS-1, ICP-A-1) |
| `description` | text | no |  | Testo ufficiale della voce |
| `sort_order` | integer | sì |  | Ordine di presentazione |

## `normative_taxonomy_versions`

Versioni delle tassonomie normative caricate dai file dati

| Colonna | Tipo | Null | Chiave | Descrizione |
|---|---|:-:|---|---|
| `id` | uuid | no | PK | Identificativo tecnico della versione |
| `taxonomy_id` | varchar(255) | no |  | Identificativo univoco della versione di tassonomia (es. NIS-ESSENZIALI-2025) |
| `title` | varchar(255) | no |  | Titolo della tassonomia |
| `source_document` | varchar(255) | no |  | Atto normativo di origine |
| `publication` | varchar(255) | sì |  | Estremi di pubblicazione |
| `effective_date` | date | sì |  | Data di applicabilità |
| `annex` | varchar(255) | sì |  | Allegato o tabella di riferimento |
| `source_url` | varchar(1000) | sì |  | URL del documento ufficiale |
| `acquired_at` | date | sì |  | Data di acquisizione della copia |
| `source_sha256` | varchar(64) | sì |  | SHA-256 del file dati importato |
| `imported_at` | timestamptz | sì |  | Momento dell'importazione |

## `obligation_document_versions`

Versioni immutabili (append-only) dei documenti di adempimento

| Colonna | Tipo | Null | Chiave | Descrizione |
|---|---|:-:|---|---|
| `id` | uuid | no | PK | Identificativo della versione |
| `document_id` | uuid | no | FK → obligation_documents | Documento di appartenenza |
| `version_number` | integer | no |  | Numero progressivo della versione nel documento |
| `content` | text | no |  | Contenuto completo del documento in JSON |
| `content_sha256` | varchar(64) | no |  | SHA-256 del contenuto, per la verifica di integrità |
| `finalized` | boolean | no |  | Vero per la versione prodotta dalla finalizzazione |
| `created_at` | timestamptz | no |  | Momento di creazione della versione |

## `obligation_documents`

Adempimenti di notifica di un incidente: pre-notifica, notifica 72h, relazione finale

| Colonna | Tipo | Null | Chiave | Descrizione |
|---|---|:-:|---|---|
| `id` | uuid | no | PK | Identificativo del documento |
| `incident_id` | uuid | no | FK → incidents | Incidente di riferimento |
| `obligation_type` | varchar(255) | no |  | Tipo di adempimento: PRE_NOTIFICATION, NOTIFICATION_72H, FINAL_REPORT |
| `status` | varchar(255) | no |  | Stato: DRAFT, FINALIZED, TRANSMITTED |
| `due_at` | timestamptz | sì |  | Termine di trasmissione |
| `transmitted_at` | timestamptz | sì |  | Momento della trasmissione registrata |
| `latest_version_number` | integer | no |  | Numero dell'ultima versione salvata |
| `finalized_version_id` | uuid | sì | FK → obligation_document_versions | Versione congelata alla finalizzazione |
| `transmitted_version_id` | uuid | sì | FK → obligation_document_versions | Versione trasmessa al CSIRT Italia |
| `transmitted_late` | boolean | sì |  | Vero se trasmesso oltre il termine |

## `significance_rules`

Criteri di significatività per servizio critico: condizione di attivazione del flusso di notifica

| Colonna | Tipo | Null | Chiave | Descrizione |
|---|---|:-:|---|---|
| `id` | uuid | no | PK | Identificativo della regola |
| `affected_service` | varchar(255) | no |  | Servizio critico a cui si applica la regola (CUP, SISTEMI_CLINICI, LABORATORIO) |
| `outage_threshold_minutes` | integer | no |  | Durata minima dell'interruzione (minuti); vale insieme alla soglia percentuale sugli utenti |
| `confidentiality_breach_significant` | boolean | no |  | Se vero, una perdita di riservatezza confermata rende l'incidente significativo indipendentemente da durata e utenti |
| `active` | boolean | no |  | Regola in vigore; se falsa la valutazione viene rifiutata |
| `served_users` | integer | no |  | Bacino di utenza del servizio: base per calcolare la percentuale di utenti impattati |
| `affected_users_threshold_percent` | integer | no |  | Percentuale minima di utenti impattati sul bacino del servizio (1-100); vale insieme alla soglia di durata |
| `integrity_breach_significant` | boolean | no |  | Se vero, una perdita di integrità confermata rende l'incidente significativo indipendentemente da durata e utenti |

## `taxonomy_discrepancies`

Tabella delle discrepanze fra voci ufficiali e modello applicativo

| Colonna | Tipo | Null | Chiave | Descrizione |
|---|---|:-:|---|---|
| `id` | uuid | no | PK | Identificativo della discrepanza |
| `entry_id` | uuid | no | FK → normative_taxonomy_entries | Voce ufficiale a cui si riferisce |
| `source_reference` | varchar(500) | no |  | Riferimento alla fonte ufficiale |
| `mapping_status` | varchar(30) | no |  | Esito della mappatura: DIRECT, PARTIAL, NOT_MAPPED |
| `model_element` | text | sì |  | Elemento del modello applicativo corrispondente |
| `adaptation` | text | sì |  | Adattamento adottato |
| `rationale` | text | no |  | Motivazione dell'adattamento |
| `created_at` | timestamp | no |  | Momento di creazione |
| `updated_at` | timestamp | no |  | Momento dell'ultima modifica |

## `taxonomy_entries`

Valori (sottocategorie) della tassonomia cyber ACN

| Colonna | Tipo | Null | Chiave | Descrizione |
|---|---|:-:|---|---|
| `id` | uuid | no | PK | Identificativo del valore |
| `predicate_id` | uuid | no | FK → taxonomy_predicates | Predicato di appartenenza |
| `value` | varchar(255) | no |  | Valore macchina |
| `expanded` | varchar(255) | no |  | Denominazione estesa |
| `description` | text | sì |  | Descrizione |
| `colour` | varchar(255) | sì |  | Colore suggerito dal file sorgente |
| `external_uuid` | varchar(255) | no |  | UUID del valore nel file sorgente |

## `taxonomy_predicates`

Predicati (categorie) della tassonomia cyber ACN

| Colonna | Tipo | Null | Chiave | Descrizione |
|---|---|:-:|---|---|
| `id` | uuid | no | PK | Identificativo del predicato |
| `taxonomy_version_id` | uuid | no | FK → taxonomy_versions | Versione di appartenenza |
| `value` | varchar(255) | no |  | Valore macchina del predicato |
| `expanded` | varchar(255) | no |  | Denominazione estesa |
| `external_uuid` | varchar(255) | no |  | UUID del predicato nel file sorgente |

## `taxonomy_versions`

Versioni della tassonomia cyber ACN in formato MISP machinetag

| Colonna | Tipo | Null | Chiave | Descrizione |
|---|---|:-:|---|---|
| `id` | uuid | no | PK | Identificativo della versione |
| `namespace` | varchar(255) | no |  | Namespace MISP (acn) |
| `description` | varchar(255) | no |  | Descrizione della tassonomia |
| `source_version` | integer | no |  | Numero di versione dichiarato dal file sorgente |
| `source_url` | varchar(1000) | sì |  | URL del file sorgente |
| `acquired_at` | timestamp | no |  | Data di acquisizione della copia |
| `imported_at` | timestamp | no |  | Momento dell'importazione |
| `checksum` | varchar(64) | sì |  | SHA-256 del file sorgente |

