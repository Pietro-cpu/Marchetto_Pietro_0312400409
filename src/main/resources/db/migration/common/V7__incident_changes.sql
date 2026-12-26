-- =====================================================================
-- V7 - Storico delle modifiche ai dati dell'incidente
--
-- Ogni modifica della scheda incidente registra, per ciascun campo
-- cambiato, il valore precedente, il nuovo valore, il momento e la
-- motivazione (obbligatoria dopo la prima trasmissione al CSIRT Italia).
-- La tabella è append-only (trigger in V8 su PostgreSQL).
-- =====================================================================

CREATE TABLE incident_changes (
    id              UUID                        NOT NULL,
    incident_id     UUID                        NOT NULL,
    changed_at      TIMESTAMP(6) WITH TIME ZONE NOT NULL,
    field_name      VARCHAR(60)                 NOT NULL,
    old_value       VARCHAR(3000),
    new_value       VARCHAR(3000),
    reason          VARCHAR(2000),
    after_transmission BOOLEAN                  NOT NULL,
    CONSTRAINT pk_incident_changes PRIMARY KEY (id),
    CONSTRAINT fk_incident_changes_incident
        FOREIGN KEY (incident_id) REFERENCES incidents (id)
);

CREATE INDEX ix_incident_changes_incident ON incident_changes (incident_id);

COMMENT ON TABLE incident_changes IS 'Storico append-only delle modifiche ai dati della scheda incidente';
COMMENT ON COLUMN incident_changes.id IS 'Identificativo della modifica';
COMMENT ON COLUMN incident_changes.incident_id IS 'Incidente modificato';
COMMENT ON COLUMN incident_changes.changed_at IS 'Momento della modifica';
COMMENT ON COLUMN incident_changes.field_name IS 'Campo della scheda modificato (nome della proprietà)';
COMMENT ON COLUMN incident_changes.old_value IS 'Valore prima della modifica (testo; vuoto se non valorizzato)';
COMMENT ON COLUMN incident_changes.new_value IS 'Valore dopo la modifica (testo; vuoto se non valorizzato)';
COMMENT ON COLUMN incident_changes.reason IS 'Motivazione della modifica; obbligatoria se almeno un documento è già stato trasmesso';
COMMENT ON COLUMN incident_changes.after_transmission IS 'Vero se la modifica è avvenuta dopo la trasmissione di almeno un documento';
