# Diagramma ER

> Le entità e gli attributi di questo diagramma corrispondono alle tabelle e alle
> colonne create dalle migrazioni Flyway (`src/main/resources/db/migration`).
> La corrispondenza è verificata automaticamente da `SchemaDocumentationTest`:
> se si modifica il DDL senza aggiornare il diagramma, la build fallisce.
>
> Le linee continue sono vincoli di chiave esterna; le linee tratteggiate sono
> riferimenti logici (codice di servizio o di voce di tassonomia) non vincolati
> da FK, per permettere di caricare nuove versioni di tassonomia senza toccare i dati
> storici.

```mermaid
erDiagram
    %% --- Incidenti e notifiche ---
    incidents ||--o| incident_classifications : "classificazione corrente"
    incidents ||--o{ incident_reclassifications : "storico"
    incidents ||--o{ incident_changes : "modifiche ai dati"
    incidents ||--o{ incident_cyber_tags : "caratterizzazione TC-ACN (facoltativa)"
    incident_cyber_tags }o--|| taxonomy_entries : "valore"
    incidents ||--o{ obligation_documents : "adempimenti (max 1 per tipo)"
    obligation_documents ||--o{ obligation_document_versions : "versioni"
    obligation_documents |o--o| obligation_document_versions : "finalized_version_id / transmitted_version_id"
    incident_reclassifications }o--o| obligation_document_versions : "notification_version_id / final_report_version_id"
    significance_rules |o..o{ incidents : "affected_service (logico)"

    %% --- Tassonomie normative ---
    normative_taxonomy_versions ||--|{ normative_taxonomy_categories : "contiene"
    normative_taxonomy_categories ||--|{ normative_taxonomy_entries : "contiene"
    normative_taxonomy_entries ||--o| taxonomy_discrepancies : "discrepanza"
    normative_taxonomy_entries |o..o{ incident_classifications : "taxonomy_id + entry_code (logico)"

    %% --- Tassonomia cyber ACN (MISP) ---
    taxonomy_versions ||--|{ taxonomy_predicates : "contiene"
    taxonomy_predicates ||--|{ taxonomy_entries : "contiene"

    incidents {
        uuid id PK
        varchar title
        varchar description
        varchar affected_service
        timestamptz detected_at
        timestamptz aware_at
        int outage_minutes
        int affected_users
        boolean confidentiality_impact
        boolean integrity_impact
        boolean availability_impact
        varchar status
        boolean significant
        timestamptz significance_evaluated_at
        timestamptz created_at
    }

    significance_rules {
        uuid id PK
        varchar affected_service
        int outage_threshold_minutes
        boolean confidentiality_breach_significant
        boolean active
        int served_users
        int affected_users_threshold_percent
        boolean integrity_breach_significant
    }

    incident_classifications {
        uuid id PK
        uuid incident_id FK
        varchar taxonomy_id
        varchar entry_code
        text description_snapshot
        timestamptz classified_at
    }

    incident_reclassifications {
        uuid id PK
        uuid incident_id FK
        varchar previous_taxonomy_id
        varchar previous_entry_code
        text previous_description
        varchar new_taxonomy_id
        varchar new_entry_code
        text new_description
        text reason
        timestamptz reclassified_at
        boolean after_notification_transmitted
        uuid notification_version_id FK
        uuid final_report_version_id FK
    }

    incident_cyber_tags {
        uuid id PK
        uuid incident_id FK
        uuid taxonomy_entry_id FK
        timestamptz tagged_at
    }

    incident_changes {
        uuid id PK
        uuid incident_id FK
        timestamptz changed_at
        varchar field_name
        varchar old_value
        varchar new_value
        varchar reason
        boolean after_transmission
    }

    obligation_documents {
        uuid id PK
        uuid incident_id FK
        varchar obligation_type
        varchar status
        timestamptz due_at
        timestamptz transmitted_at
        int latest_version_number
        uuid finalized_version_id FK
        uuid transmitted_version_id FK
        boolean transmitted_late
    }

    obligation_document_versions {
        uuid id PK
        uuid document_id FK
        int version_number
        text content
        varchar content_sha256
        boolean finalized
        timestamptz created_at
    }

    normative_taxonomy_versions {
        uuid id PK
        varchar taxonomy_id
        varchar title
        varchar source_document
        varchar publication
        date effective_date
        varchar annex
        varchar source_url
        date acquired_at
        varchar source_sha256
        timestamptz imported_at
    }

    normative_taxonomy_categories {
        uuid id PK
        uuid taxonomy_version_id FK
        varchar category_code
        varchar name
        int sort_order
    }

    normative_taxonomy_entries {
        uuid id PK
        uuid category_id FK
        varchar entry_code
        text description
        int sort_order
    }

    taxonomy_discrepancies {
        uuid id PK
        uuid entry_id FK
        varchar source_reference
        varchar mapping_status
        text model_element
        text adaptation
        text rationale
        timestamp created_at
        timestamp updated_at
    }

    taxonomy_versions {
        uuid id PK
        varchar namespace
        varchar description
        int source_version
        varchar source_url
        timestamp acquired_at
        timestamp imported_at
        varchar checksum
    }

    taxonomy_predicates {
        uuid id PK
        uuid taxonomy_version_id FK
        varchar value
        varchar expanded
        varchar external_uuid
    }

    taxonomy_entries {
        uuid id PK
        uuid predicate_id FK
        varchar value
        varchar expanded
        text description
        varchar colour
        varchar external_uuid
    }
```
