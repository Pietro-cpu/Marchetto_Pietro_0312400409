-- =====================================================================
-- V8 (solo PostgreSQL) - Lo storico delle modifiche all'incidente è
-- append-only: UPDATE e DELETE sono rifiutati anche fuori dall'applicazione.
-- =====================================================================
CREATE OR REPLACE FUNCTION forbid_incident_change_edits() RETURNS trigger AS $$
BEGIN
    RAISE EXCEPTION 'incident_changes è append-only: % non consentito', TG_OP;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_incident_changes_immutable
    BEFORE UPDATE OR DELETE ON incident_changes
    FOR EACH ROW EXECUTE FUNCTION forbid_incident_change_edits();
