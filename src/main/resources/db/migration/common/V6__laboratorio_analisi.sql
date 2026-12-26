-- =====================================================================
-- V6 - Il terzo servizio critico diventa il Laboratorio analisi (LIS)
--
-- L'IAM del personale è sostituito dal sistema informativo di laboratorio:
-- è gestito direttamente dall'azienda sanitaria (l'autenticazione può
-- essere regionale) ed è citato nei comunicati ufficiali sul caso
-- ULSS 6 Euganea (5 e 6 dicembre 2021).
--
--                  durata   bacino   % utenti  riservatezza  integrità
-- LABORATORIO        60      2.500     15%        sì           sì
--
-- Bacino: pazienti con esami di laboratorio in corso in un giorno medio.
-- Gli incidenti già registrati su IAM passano a LABORATORIO; le versioni
-- dei documenti già create restano immutate con il valore originale.
-- Motivazione delle soglie: docs/contesto-e-criteri.md
-- =====================================================================

ALTER TABLE incidents DROP CONSTRAINT ck_incidents_service;
ALTER TABLE significance_rules DROP CONSTRAINT ck_significance_rules_service;

UPDATE incidents SET affected_service = 'LABORATORIO' WHERE affected_service = 'IAM';

UPDATE significance_rules
   SET affected_service = 'LABORATORIO',
       outage_threshold_minutes = 60, served_users = 2500,
       affected_users_threshold_percent = 15,
       confidentiality_breach_significant = TRUE, integrity_breach_significant = TRUE
 WHERE affected_service = 'IAM';

ALTER TABLE incidents ADD CONSTRAINT ck_incidents_service
    CHECK (affected_service IN ('CUP', 'SISTEMI_CLINICI', 'LABORATORIO'));
ALTER TABLE significance_rules ADD CONSTRAINT ck_significance_rules_service
    CHECK (affected_service IN ('CUP', 'SISTEMI_CLINICI', 'LABORATORIO'));

COMMENT ON COLUMN significance_rules.affected_service IS 'Servizio critico a cui si applica la regola (CUP, SISTEMI_CLINICI, LABORATORIO)';
