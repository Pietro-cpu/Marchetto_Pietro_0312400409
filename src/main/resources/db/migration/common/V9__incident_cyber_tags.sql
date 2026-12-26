-- =====================================================================
-- V9 - Caratterizzazione facoltativa con la Tassonomia Cyber ACN (TC-ACN)
--
-- Oltre alla classificazione normativa (obbligatoria, una sola voce),
-- l'incidente può essere descritto con uno o più attributi della TC-ACN
-- (formato MISP machinetag, es. acn:threat-type="ransomware"). Il dato è
-- facoltativo e confluisce nei campi facoltativi di notifica e relazione
-- finale; i documenti finalizzati ne conservano il valore del momento.
-- =====================================================================

CREATE TABLE incident_cyber_tags (
    id                 UUID                        NOT NULL,
    incident_id        UUID                        NOT NULL,
    taxonomy_entry_id  UUID                        NOT NULL,
    tagged_at          TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    CONSTRAINT pk_incident_cyber_tags PRIMARY KEY (id),
    CONSTRAINT uk_incident_cyber_tags UNIQUE (incident_id, taxonomy_entry_id),
    CONSTRAINT fk_incident_cyber_tags_incident
        FOREIGN KEY (incident_id) REFERENCES incidents (id),
    CONSTRAINT fk_incident_cyber_tags_entry
        FOREIGN KEY (taxonomy_entry_id) REFERENCES taxonomy_entries (id)
);

CREATE INDEX ix_incident_cyber_tags_incident ON incident_cyber_tags (incident_id);

COMMENT ON TABLE incident_cyber_tags IS 'Attributi facoltativi della Tassonomia Cyber ACN associati all''incidente';
COMMENT ON COLUMN incident_cyber_tags.id IS 'Identificativo dell''associazione';
COMMENT ON COLUMN incident_cyber_tags.incident_id IS 'Incidente caratterizzato';
COMMENT ON COLUMN incident_cyber_tags.taxonomy_entry_id IS 'Valore della TC-ACN (predicato e valore, tabella taxonomy_entries)';
COMMENT ON COLUMN incident_cyber_tags.tagged_at IS 'Momento in cui l''attributo è stato associato';
