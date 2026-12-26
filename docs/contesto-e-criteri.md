# Contestualizzazione e criteri di significatività

> I valori corrispondono alla sezione 4.1 dell'analisi. ✍️ Le motivazioni vanno
> riviste e argomentate dallo studente in relazione.

## Contesto organizzativo

**Settore:** Sanità (D.Lgs. 138/2024, allegato I; Legge 90/2024, art. 1, che cita
espressamente le aziende sanitarie locali). Organizzazione di riferimento:
**azienda sanitaria territoriale ipotetica di medio-grandi dimensioni**, con più
presidi ospedalieri e ambulatoriali, ispirata al caso dell'attacco ransomware
all'Azienda ULSS 6 Euganea del 3 dicembre 2021 (comunicati stampa ufficiali del
5/12/2021, 6/12/2021, 16/01/2022 e 20/01/2022). L'organizzazione è assunta come
**soggetto essenziale** (classificazione `NIS-ESSENZIALI-2025`, Allegato 4). ✍️
Motivare la categoria.

Il caso reale serve a motivare le scelte; tutti i dati dello scenario e delle
soglie sono ipotetici e non vengono attribuiti all'ente reale.

**Servizi critici considerati:**

| Codice | Servizio | Dati trattati | Effetto di un'interruzione |
|---|---|---|---|
| `CUP` | Centro Unico di Prenotazione | anagrafiche, prenotazioni di prestazioni sanitarie | ritardi nell'accesso alle prestazioni; esistono canali alternativi (sportello, telefono) |
| `SISTEMI_CLINICI` | Cartella clinica elettronica (CCE) e applicativi clinico-diagnostici | dati sanitari (art. 9 GDPR) | impatto diretto sulla continuità di cura; ricorso a procedure cartacee |
| `IAM` | Gestione delle identità e degli accessi del personale | credenziali, profili di autorizzazione | blocco degli accessi agli altri servizi; una compromissione abilita movimenti laterali |

Nel caso ULSS 6 i comunicati citano esplicitamente criticità su CUP, cartelle
cliniche informatizzate, laboratorio e radiologie. L'IAM è inserito come
componente infrastrutturale da cui dipendono gli altri due servizi, non perché sia
stato documentato come bersaglio dell'attacco.

## Criteri come regole implementabili

Per l'incidente *i* sul servizio *S*, con regola *R(S)* attiva:

```
significativo(i) ⇔ ( durata(i) ≥ R(S).sogliaDurata
                     ∧ utenti(i) / R(S).bacinoUtenti ≥ R(S).sogliaPercentuale )
                 ∨ ( R(S).riservatezzaSignificativa ∧ perditaRiservatezza(i) )
                 ∨ ( R(S).integritàSignificativa    ∧ perditaIntegrità(i) )
```

- Le due soglie di disponibilità (durata **e** percentuale di utenti) devono essere
  raggiunte **entrambe**.
- Perdita di riservatezza e perdita di integrità confermate sono **condizioni
  indipendenti**: attivano il flusso senza attendere le soglie di disponibilità.
- Il valore di soglia è **il primo valore che attiva** il flusso.
- La percentuale è confrontata in aritmetica intera
  (`utenti × 100 ≥ soglia% × bacino`), così il valore di confine non dipende da
  arrotondamenti: il numero minimo di utenti è `⌈bacino × soglia% / 100⌉`.

| Servizio | Durata (min) | Bacino utenti | Utenti impattati | = utenti minimi | Riservatezza | Integrità |
|---|---:|---:|---:|---:|:-:|:-:|
| `CUP` | ≥ 120 | 8.000 | ≥ 20% | 1.600 | sì | sì |
| `SISTEMI_CLINICI` | ≥ 30 | 3.000 | ≥ 10% | 300 | sì | sì |
| `IAM` | ≥ 60 | 9.000 | ≥ 25% | 2.250 | sì | sì |

Il **bacino di utenti** è la base della percentuale: per il CUP gli utenti medi
giornalieri del servizio, per la CCE gli operatori sanitari abilitati, per l'IAM gli
account attivi del personale. ✍️ Valori ipotetici da motivare.

Implementazione: `SignificanceEvaluationService.apply()`; valori in
`V5__soglie_percentuali.sql`; modificabili a runtime dall'interfaccia (sezione
"Soglie") o da `PUT /api/significance-rules/{servizio}`.

L'esito positivo è **condizione necessaria** per creare i documenti di adempimento:
`POST /api/incidents/{id}/obligation-documents` restituisce 422 per un incidente sotto
soglia, con il dettaglio di ciascun criterio.

## Valutazione organizzativa e valutazione normativa

Le soglie sono **livelli di servizio attesi (SL)** dell'organizzazione ipotetica,
nel senso della misura DE.CM-01: obiettivi misurabili stabiliti in autonomia dal
soggetto, che non coincidono necessariamente con gli SLA contrattuali (ACN, *Guida
alla lettura delle specifiche di base*, glossario; *Definizione del processo di
gestione degli incidenti*, nota 21). La violazione di uno SL configura la fattispecie
IS-3 degli Allegati 3 e 4.

Le soglie interne **non sostituiscono né restringono** i criteri normativi: servono a
decidere quando il software attiva il flusso. ✍️ Discutere in relazione il limite
della regola congiunta (durata **e** utenti): un'interruzione lunga che colpisce pochi
utenti non attiva il flusso automatico, quindi l'operatore resta responsabile della
qualificazione normativa.

## Motivazione delle soglie ✍️

- **CUP - 120 minuti e 20% degli utenti.** Servizio amministrativo con canali
  alternativi: si accetta un'interruzione più lunga prima di considerarla
  significativa. ✍️
- **Sistemi clinici (CCE) - 30 minuti e 10% degli operatori.** L'indisponibilità
  incide sulla continuità assistenziale: soglie più basse. ✍️
- **IAM - 60 minuti e 25% degli account.** Servizio abilitante: il suo fermo blocca
  gli altri servizi; la percentuale più alta esclude i problemi localizzati
  (singolo presidio). ✍️
- **Perdita di riservatezza.** Riguarda dati sanitari (CUP, CCE) o credenziali (IAM):
  significativa indipendentemente da durata e utenti (fattispecie IS-1). ✍️
- **Perdita di integrità.** Alterazione non autorizzata di dati clinici, di
  prenotazione o di profili di autorizzazione con impatto verso l'esterno: significativa
  indipendentemente da durata e utenti (fattispecie IS-2). ✍️

## Verifica dei confini

`NotificationThresholdScenarioTest`:

| Scenario | Servizio | Durata | Utenti | Esito |
|---|---|---:|---:|---|
| Immediatamente sopra | SISTEMI_CLINICI | 30 | 300 (10%) | flusso attivato, 3 documenti creati |
| Immediatamente sotto | SISTEMI_CLINICI | 30 | 299 (9,97%) | 422, nessun documento |

Il test verifica anche, per tutti e tre i servizi:
- i confini su ciascuno dei due criteri congiunti (soglia − 1 sull'uno, con l'altro raggiunto);
- che la sola durata, anche molto lunga, non basti;
- i criteri indipendenti di riservatezza e integrità;
- che le regole configurate coincidano con questa tabella.
