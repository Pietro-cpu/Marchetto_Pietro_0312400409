# Contestualizzazione e criteri di significatività

> Bozza basata sulle scelte già presenti nel codice. ✍️ Le motivazioni vanno
> riviste e argomentate dallo studente in relazione.

## Contesto organizzativo

**Settore:** Sanità (D.Lgs. 138/2024, allegato I). Organizzazione di riferimento:
azienda sanitaria territoriale fittizia, assunta come **soggetto essenziale**
(classificazione `NIS-ESSENZIALI-2025`).

**Servizi critici considerati:**

| Codice | Servizio | Dati trattati | Effetto di un'interruzione |
|---|---|---|---|
| `CUP` | Centro Unico di Prenotazione | anagrafiche, prenotazioni | ritardi nell'accesso alle prestazioni; esistono canali alternativi (sportello, telefono) |
| `SISTEMI_CLINICI` | Cartella clinica elettronica e applicativi di reparto | dati sanitari (art. 9 GDPR) | impatto diretto sulla continuità di cura; ricorso a procedure cartacee |
| `IAM` | Gestione delle identità e degli accessi | credenziali, profili di autorizzazione | blocco degli accessi a tutti gli altri servizi; una compromissione abilita movimenti laterali |

## Criteri come regole implementabili

Per l'incidente *i* sul servizio *S*, con regola *R(S)* attiva:

```
significativo(i) ⇔ durata(i)  ≥ R(S).sogliaDurata
                 ∨ utenti(i)  ≥ R(S).sogliaUtenti
                 ∨ (R(S).riservatezzaSignificativa ∧ impattoRiservatezza(i))
```

Il valore di soglia è **il primo valore che attiva** il flusso di notifica.

| Servizio | Durata (min) | Utenti impattati | Perdita di riservatezza sempre significativa |
|---|---:|---:|:-:|
| `CUP` | 60 | 100 | no |
| `SISTEMI_CLINICI` | 30 | 20 | sì |
| `IAM` | 30 | 20 | sì |

Implementazione: `SignificanceEvaluationService.apply()`; valori iniziali in
`V2__significance_rules.sql`; modificabili a runtime dall'interfaccia o da
`PUT /api/significance-rules/{servizio}`.

L'esito positivo è **condizione necessaria** per creare i documenti di adempimento:
`POST /api/incidents/{id}/obligation-documents` restituisce 422 per un incidente sotto
soglia, con il dettaglio di ciascun criterio.

## Motivazione delle soglie ✍️

- **CUP - 60 minuti / 100 utenti.** Servizio amministrativo con canali alternativi:
  un'interruzione breve non compromette la cura. ✍️ Giustificare il valore, ad esempio
  con il volume medio di prenotazioni orarie dell'organizzazione ipotizzata.
- **Sistemi clinici - 30 minuti / 20 utenti.** L'indisponibilità impatta la
  continuità assistenziale; 20 utenti corrisponde all'ordine di grandezza del
  personale di un reparto. ✍️
- **IAM - 30 minuti / 20 utenti.** Servizio abilitante: il suo fermo blocca gli altri
  servizi. ✍️
- **Perdita di riservatezza.** Sui sistemi clinici riguarda dati sanitari; sull'IAM
  credenziali che abilitano l'accesso ad altri sistemi. In entrambi i casi l'evento è
  trattato come significativo indipendentemente da durata e numero di utenti. Sul CUP
  il criterio è disattivato per non attivare il flusso per eventi minori. ✍️

## Verifica dei confini

`NotificationThresholdScenarioTest`:

| Scenario | Servizio | Durata | Utenti | Esito |
|---|---|---:|---:|---|
| Immediatamente sopra | SISTEMI_CLINICI | 30 | 19 | flusso attivato, 3 documenti creati |
| Immediatamente sotto | SISTEMI_CLINICI | 29 | 19 | 422, nessun documento |

Il test verifica anche i confini per tutti e tre i servizi, sia sulla durata sia
sugli utenti, il criterio di riservatezza e che le regole configurate coincidano con
questa tabella.
