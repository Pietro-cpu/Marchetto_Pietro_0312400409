-- =====================================================================
-- V2 - Criteri di significatività del contesto organizzativo
-- (Azienda sanitaria, soggetto essenziale - settore Sanità)
-- Motivazione delle soglie: vedere docs/contesto-e-criteri.md
-- Le soglie restano modificabili a runtime da PUT /api/significance-rules/{servizio}.
-- =====================================================================
INSERT INTO significance_rules
    (id, affected_service, outage_threshold_minutes, affected_users_threshold,
     confidentiality_breach_significant, active)
VALUES
    ('6c1f0d3e-2b7a-4f51-9a0e-1d2c3b4a5f01', 'CUP',             60, 100, FALSE, TRUE),
    ('6c1f0d3e-2b7a-4f51-9a0e-1d2c3b4a5f02', 'SISTEMI_CLINICI', 30,  20, TRUE,  TRUE),
    ('6c1f0d3e-2b7a-4f51-9a0e-1d2c3b4a5f03', 'IAM',             30,  20, TRUE,  TRUE);
