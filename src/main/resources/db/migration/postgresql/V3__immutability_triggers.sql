-- =====================================================================
-- V3 (solo PostgreSQL) - Immutabilità a livello di database
-- Le versioni dei documenti di adempimento sono append-only: qualsiasi
-- UPDATE o DELETE viene rifiutato anche se eseguito fuori dall'applicazione.
-- Lo storico delle riclassificazioni è append-only, salvo l'unico campo
-- valorizzato in seguito (final_report_version_id, da NULL a un valore).
-- =====================================================================
CREATE OR REPLACE FUNCTION forbid_version_changes() RETURNS trigger AS $$
BEGIN
    RAISE EXCEPTION 'obligation_document_versions è append-only: % non consentito', TG_OP;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_versions_immutable
    BEFORE UPDATE OR DELETE ON obligation_document_versions
    FOR EACH ROW EXECUTE FUNCTION forbid_version_changes();

CREATE OR REPLACE FUNCTION guard_reclassification_changes() RETURNS trigger AS $$
BEGIN
    IF TG_OP = 'DELETE' THEN
        RAISE EXCEPTION 'incident_reclassifications è append-only: DELETE non consentito';
    END IF;
    IF OLD.final_report_version_id IS NOT NULL
       OR (NEW.id, NEW.incident_id, NEW.previous_taxonomy_id, NEW.previous_entry_code,
           NEW.new_taxonomy_id, NEW.new_entry_code, NEW.reason, NEW.reclassified_at,
           NEW.after_notification_transmitted, NEW.notification_version_id)
          IS DISTINCT FROM
          (OLD.id, OLD.incident_id, OLD.previous_taxonomy_id, OLD.previous_entry_code,
           OLD.new_taxonomy_id, OLD.new_entry_code, OLD.reason, OLD.reclassified_at,
           OLD.after_notification_transmitted, OLD.notification_version_id) THEN
        RAISE EXCEPTION 'incident_reclassifications: modifica non consentita';
    END IF;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_reclassifications_guard
    BEFORE UPDATE OR DELETE ON incident_reclassifications
    FOR EACH ROW EXECUTE FUNCTION guard_reclassification_changes();
