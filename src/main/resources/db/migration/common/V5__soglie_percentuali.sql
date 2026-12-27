-- =====================================================================
-- V5 - Criteri di significatività: soglie della sezione 4.1
--
--   significativo  ⇔  (durata ≥ soglia_minuti  ∧  % utenti ≥ soglia_percentuale)
--                  ∨  (perdita di riservatezza  ∧  criterio attivo)
--                  ∨  (perdita di integrità     ∧  criterio attivo)
--
-- La soglia sugli utenti diventa una percentuale del bacino di utenza del
-- servizio (served_users), al posto del numero assoluto della V2.
-- Le migrazioni già applicate non si modificano: questa migrazione
-- trasforma la tabella e aggiorna i valori.
-- Motivazione delle soglie: docs/contesto-e-criteri.md
-- =====================================================================

ALTER TABLE significance_rules DROP CONSTRAINT ck_significance_rules_thresholds;
ALTER TABLE significance_rules DROP COLUMN affected_users_threshold;

ALTER TABLE significance_rules ADD COLUMN served_users INTEGER;
ALTER TABLE significance_rules ADD COLUMN affected_users_threshold_percent INTEGER;
ALTER TABLE significance_rules ADD COLUMN integrity_breach_significant BOOLEAN;

--                  durata   bacino   % utenti  riservatezza  integrità
-- CUP               120      8.000     20%        sì           sì
-- SISTEMI_CLINICI    30      3.000     10%        sì           sì
-- IAM                60      9.000     25%        sì           sì
UPDATE significance_rules
   SET outage_threshold_minutes = 120, served_users = 8000,
       affected_users_threshold_percent = 20,
       confidentiality_breach_significant = TRUE, integrity_breach_significant = TRUE
 WHERE affected_service = 'CUP';

UPDATE significance_rules
   SET outage_threshold_minutes = 30, served_users = 3000,
       affected_users_threshold_percent = 10,
       confidentiality_breach_significant = TRUE, integrity_breach_significant = TRUE
 WHERE affected_service = 'SISTEMI_CLINICI';

UPDATE significance_rules
   SET outage_threshold_minutes = 60, served_users = 9000,
       affected_users_threshold_percent = 25,
       confidentiality_breach_significant = TRUE, integrity_breach_significant = TRUE
 WHERE affected_service = 'IAM';

ALTER TABLE significance_rules ALTER COLUMN served_users SET NOT NULL;
ALTER TABLE significance_rules ALTER COLUMN affected_users_threshold_percent SET NOT NULL;
ALTER TABLE significance_rules ALTER COLUMN integrity_breach_significant SET NOT NULL;

ALTER TABLE significance_rules ADD CONSTRAINT ck_significance_rules_thresholds
    CHECK (outage_threshold_minutes > 0
           AND served_users > 0
           AND affected_users_threshold_percent BETWEEN 1 AND 100);

COMMENT ON COLUMN significance_rules.outage_threshold_minutes IS 'Durata minima dell''interruzione (minuti); vale insieme alla soglia percentuale sugli utenti';
COMMENT ON COLUMN significance_rules.served_users IS 'Bacino di utenza del servizio: base per calcolare la percentuale di utenti impattati';
COMMENT ON COLUMN significance_rules.affected_users_threshold_percent IS 'Percentuale minima di utenti impattati sul bacino del servizio (1-100); vale insieme alla soglia di durata';
COMMENT ON COLUMN significance_rules.confidentiality_breach_significant IS 'Se vero, una perdita di riservatezza confermata rende l''incidente significativo indipendentemente da durata e utenti';
COMMENT ON COLUMN significance_rules.integrity_breach_significant IS 'Se vero, una perdita di integrità confermata rende l''incidente significativo indipendentemente da durata e utenti';
