-- =====================================================================
-- V1 - Schema dell'applicazione NIS2 Incident Management
-- Compatibile con PostgreSQL (produzione) e H2 in modalità PostgreSQL (test).
-- Hibernate è configurato con ddl-auto=validate: le entità JPA devono
-- corrispondere esattamente a queste tabelle.
-- =====================================================================

-- ---------------------------------------------------------------------
-- Contesto organizzativo: regole di significatività per servizio critico
-- ---------------------------------------------------------------------
CREATE TABLE significance_rules (
    id                                  UUID         NOT NULL,
    affected_service                    VARCHAR(255) NOT NULL,
    outage_threshold_minutes            INTEGER      NOT NULL,
    affected_users_threshold            INTEGER      NOT NULL,
    confidentiality_breach_significant  BOOLEAN      NOT NULL,
    active                              BOOLEAN      NOT NULL,
    CONSTRAINT pk_significance_rules PRIMARY KEY (id),
    CONSTRAINT uk_significance_rules_service UNIQUE (affected_service),
    CONSTRAINT ck_significance_rules_service
        CHECK (affected_service IN ('CUP', 'SISTEMI_CLINICI', 'IAM')),
    CONSTRAINT ck_significance_rules_thresholds
        CHECK (outage_threshold_minutes > 0 AND affected_users_threshold > 0)
);

-- ---------------------------------------------------------------------
-- Incidenti
-- ---------------------------------------------------------------------
CREATE TABLE incidents (
    id                         UUID                        NOT NULL,
    title                      VARCHAR(150)                NOT NULL,
    description                VARCHAR(3000)               NOT NULL,
    affected_service           VARCHAR(40)                 NOT NULL,
    detected_at                TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    aware_at                   TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    outage_minutes             INTEGER,
    affected_users             INTEGER                     NOT NULL,
    confidentiality_impact     BOOLEAN,
    integrity_impact           BOOLEAN,
    availability_impact        BOOLEAN,
    status                     VARCHAR(30)                 NOT NULL,
    significant                BOOLEAN,
    significance_evaluated_at  TIMESTAMP(6) WITH TIME ZONE,
    created_at                 TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    CONSTRAINT pk_incidents PRIMARY KEY (id),
    CONSTRAINT ck_incidents_service
        CHECK (affected_service IN ('CUP', 'SISTEMI_CLINICI', 'IAM')),
    CONSTRAINT ck_incidents_status
        CHECK (status IN ('OPEN', 'UNDER_ASSESSMENT', 'CLOSED')),
    CONSTRAINT ck_incidents_values
        CHECK (affected_users >= 0 AND (outage_minutes IS NULL OR outage_minutes >= 0))
);

-- ---------------------------------------------------------------------
-- Tassonomie normative (ACN / determinazioni / DPCM), versionate
-- ---------------------------------------------------------------------
CREATE TABLE normative_taxonomy_versions (
    id               UUID          NOT NULL,
    taxonomy_id      VARCHAR(255)  NOT NULL,
    title            VARCHAR(255)  NOT NULL,
    source_document  VARCHAR(255)  NOT NULL,
    publication      VARCHAR(255),
    effective_date   DATE,
    annex            VARCHAR(255),
    source_url       VARCHAR(1000),
    acquired_at      DATE,
    source_sha256    VARCHAR(64),
    imported_at      TIMESTAMP(6) WITH TIME ZONE,
    CONSTRAINT pk_normative_taxonomy_versions PRIMARY KEY (id),
    CONSTRAINT uk_normative_taxonomy_versions_taxonomy UNIQUE (taxonomy_id)
);

CREATE TABLE normative_taxonomy_categories (
    id                   UUID         NOT NULL,
    taxonomy_version_id  UUID         NOT NULL,
    category_code        VARCHAR(255) NOT NULL,
    name                 VARCHAR(300) NOT NULL,
    sort_order           INTEGER,
    CONSTRAINT pk_normative_taxonomy_categories PRIMARY KEY (id),
    CONSTRAINT fk_normative_categories_version
        FOREIGN KEY (taxonomy_version_id) REFERENCES normative_taxonomy_versions (id)
);

CREATE TABLE normative_taxonomy_entries (
    id           UUID         NOT NULL,
    category_id  UUID         NOT NULL,
    entry_code   VARCHAR(255) NOT NULL,
    description  TEXT         NOT NULL,
    sort_order   INTEGER,
    CONSTRAINT pk_normative_taxonomy_entries PRIMARY KEY (id),
    CONSTRAINT uk_normative_entries_category_code UNIQUE (category_id, entry_code),
    CONSTRAINT fk_normative_entries_category
        FOREIGN KEY (category_id) REFERENCES normative_taxonomy_categories (id)
);

CREATE TABLE taxonomy_discrepancies (
    id                UUID         NOT NULL,
    entry_id          UUID         NOT NULL,
    source_reference  VARCHAR(500) NOT NULL,
    mapping_status    VARCHAR(30)  NOT NULL,
    model_element     TEXT,
    adaptation        TEXT,
    rationale         TEXT         NOT NULL,
    created_at        TIMESTAMP(6) NOT NULL,
    updated_at        TIMESTAMP(6) NOT NULL,
    CONSTRAINT pk_taxonomy_discrepancies PRIMARY KEY (id),
    CONSTRAINT uk_discrepancy_entry UNIQUE (entry_id),
    CONSTRAINT fk_discrepancies_entry
        FOREIGN KEY (entry_id) REFERENCES normative_taxonomy_entries (id),
    CONSTRAINT ck_discrepancies_status
        CHECK (mapping_status IN ('DIRECT', 'PARTIAL', 'NOT_MAPPED'))
);

-- ---------------------------------------------------------------------
-- Tassonomia cyber ACN (formato MISP machinetag), versionata
-- ---------------------------------------------------------------------
CREATE TABLE taxonomy_versions (
    id              UUID          NOT NULL,
    namespace       VARCHAR(255)  NOT NULL,
    description     VARCHAR(255)  NOT NULL,
    source_version  INTEGER       NOT NULL,
    source_url      VARCHAR(1000),
    acquired_at     TIMESTAMP(6)  NOT NULL,
    imported_at     TIMESTAMP(6)  NOT NULL,
    checksum        VARCHAR(64),
    CONSTRAINT pk_taxonomy_versions PRIMARY KEY (id),
    CONSTRAINT uk_taxonomy_versions_ns_version UNIQUE (namespace, source_version)
);

CREATE TABLE taxonomy_predicates (
    id                   UUID         NOT NULL,
    taxonomy_version_id  UUID         NOT NULL,
    value                VARCHAR(255) NOT NULL,
    expanded             VARCHAR(255) NOT NULL,
    external_uuid        VARCHAR(255) NOT NULL,
    CONSTRAINT pk_taxonomy_predicates PRIMARY KEY (id),
    CONSTRAINT uk_taxonomy_predicates_value UNIQUE (taxonomy_version_id, value),
    CONSTRAINT uk_taxonomy_predicates_uuid UNIQUE (external_uuid),
    CONSTRAINT fk_taxonomy_predicates_version
        FOREIGN KEY (taxonomy_version_id) REFERENCES taxonomy_versions (id)
);

CREATE TABLE taxonomy_entries (
    id             UUID         NOT NULL,
    predicate_id   UUID         NOT NULL,
    value          VARCHAR(255) NOT NULL,
    expanded       VARCHAR(255) NOT NULL,
    description    TEXT,
    colour         VARCHAR(255),
    external_uuid  VARCHAR(255) NOT NULL,
    CONSTRAINT pk_taxonomy_entries PRIMARY KEY (id),
    CONSTRAINT uk_taxonomy_entries_value UNIQUE (predicate_id, value),
    CONSTRAINT uk_taxonomy_entries_uuid UNIQUE (external_uuid),
    CONSTRAINT fk_taxonomy_entries_predicate
        FOREIGN KEY (predicate_id) REFERENCES taxonomy_predicates (id)
);

-- ---------------------------------------------------------------------
-- Classificazione corrente e storico delle riclassificazioni
-- ---------------------------------------------------------------------
CREATE TABLE incident_classifications (
    id                    UUID                        NOT NULL,
    incident_id           UUID                        NOT NULL,
    taxonomy_id           VARCHAR(255)                NOT NULL,
    entry_code            VARCHAR(255)                NOT NULL,
    description_snapshot  TEXT,
    classified_at         TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    CONSTRAINT pk_incident_classifications PRIMARY KEY (id),
    CONSTRAINT uk_incident_classifications_incident UNIQUE (incident_id),
    CONSTRAINT fk_classifications_incident
        FOREIGN KEY (incident_id) REFERENCES incidents (id)
);

-- ---------------------------------------------------------------------
-- Documenti di adempimento e loro versioni immutabili
-- ---------------------------------------------------------------------
CREATE TABLE obligation_documents (
    id                      UUID                        NOT NULL,
    incident_id             UUID                        NOT NULL,
    obligation_type         VARCHAR(255)                NOT NULL,
    status                  VARCHAR(255)                NOT NULL,
    due_at                  TIMESTAMP(6) WITH TIME ZONE,
    transmitted_at          TIMESTAMP(6) WITH TIME ZONE,
    latest_version_number   INTEGER                     NOT NULL,
    finalized_version_id    UUID,
    transmitted_version_id  UUID,
    transmitted_late        BOOLEAN,
    CONSTRAINT pk_obligation_documents PRIMARY KEY (id),
    CONSTRAINT uk_incident_obligation_type UNIQUE (incident_id, obligation_type),
    CONSTRAINT fk_obligation_documents_incident
        FOREIGN KEY (incident_id) REFERENCES incidents (id),
    CONSTRAINT ck_obligation_documents_type
        CHECK (obligation_type IN ('PRE_NOTIFICATION', 'NOTIFICATION_72H', 'FINAL_REPORT')),
    CONSTRAINT ck_obligation_documents_status
        CHECK (status IN ('DRAFT', 'FINALIZED', 'TRANSMITTED')),
    -- un documento trasmesso deve indicare quando e quale versione
    CONSTRAINT ck_obligation_documents_transmission
        CHECK (status <> 'TRANSMITTED'
               OR (transmitted_at IS NOT NULL AND transmitted_version_id IS NOT NULL))
);

CREATE TABLE obligation_document_versions (
    id              UUID                        NOT NULL,
    document_id     UUID                        NOT NULL,
    version_number  INTEGER                     NOT NULL,
    content         TEXT                        NOT NULL,
    content_sha256  VARCHAR(64)                 NOT NULL,
    finalized       BOOLEAN                     NOT NULL,
    created_at      TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    CONSTRAINT pk_obligation_document_versions PRIMARY KEY (id),
    CONSTRAINT uk_document_version UNIQUE (document_id, version_number),
    CONSTRAINT fk_versions_document
        FOREIGN KEY (document_id) REFERENCES obligation_documents (id)
);

-- Riferimenti dei documenti alle proprie versioni finalizzata e trasmessa
ALTER TABLE obligation_documents
    ADD CONSTRAINT fk_documents_finalized_version
    FOREIGN KEY (finalized_version_id) REFERENCES obligation_document_versions (id);

ALTER TABLE obligation_documents
    ADD CONSTRAINT fk_documents_transmitted_version
    FOREIGN KEY (transmitted_version_id) REFERENCES obligation_document_versions (id);

CREATE TABLE incident_reclassifications (
    id                              UUID                        NOT NULL,
    incident_id                     UUID                        NOT NULL,
    previous_taxonomy_id            VARCHAR(255)                NOT NULL,
    previous_entry_code             VARCHAR(255)                NOT NULL,
    previous_description            TEXT,
    new_taxonomy_id                 VARCHAR(255)                NOT NULL,
    new_entry_code                  VARCHAR(255)                NOT NULL,
    new_description                 TEXT,
    reason                          TEXT                        NOT NULL,
    reclassified_at                 TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    after_notification_transmitted  BOOLEAN                     NOT NULL,
    notification_version_id         UUID,
    final_report_version_id         UUID,
    CONSTRAINT pk_incident_reclassifications PRIMARY KEY (id),
    CONSTRAINT fk_reclassifications_incident
        FOREIGN KEY (incident_id) REFERENCES incidents (id),
    CONSTRAINT fk_reclassifications_notification_version
        FOREIGN KEY (notification_version_id) REFERENCES obligation_document_versions (id),
    CONSTRAINT fk_reclassifications_final_version
        FOREIGN KEY (final_report_version_id) REFERENCES obligation_document_versions (id)
);

CREATE INDEX ix_obligation_documents_incident ON obligation_documents (incident_id);
CREATE INDEX ix_reclassifications_incident ON incident_reclassifications (incident_id);
CREATE INDEX ix_normative_categories_version ON normative_taxonomy_categories (taxonomy_version_id);
