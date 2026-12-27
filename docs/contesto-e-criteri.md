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
**soggetto essenziale**. ✍️ Motivare la categoria.

**Tassonomia di classificazione.** Gli incidenti si classificano con la Tabella 1
del DPCM 111/2025 (`DPCM-111-2025-ICP`); le altre tassonomie restano caricate e
consultabili. La scelta è un'impostazione (`nis2.classification.taxonomies`),
modificabile senza cambiare codice né database. ✍️ Da confermare con il relatore:
la Tabella 1 si riferisce ai soggetti inclusi nel Perimetro di sicurezza nazionale
cibernetica, mentre per le notifiche NIS (D.Lgs. 138/2024, art. 25) la
determinazione ACN 379907/2025 definisce le voci IS-1…IS-4 (vedi
[tassonomia.md](tassonomia.md#tassonomia-di-classificazione-e-caratterizzazione-facoltativa)).

Il caso reale serve a motivare le scelte; tutti i dati dello scenario e delle
soglie sono ipotetici e non vengono attribuiti all'ente reale.

**Servizi critici considerati:**

| Codice | Servizio | Dati trattati | Effetto di un'interruzione |
|---|---|---|---|
| `CUP` | Centro Unico di Prenotazione | anagrafiche, prenotazioni di prestazioni sanitarie | ritardi nell'accesso alle prestazioni; esistono canali alternativi (sportello, telefono) |
| `SISTEMI_CLINICI` | Cartella clinica elettronica (CCE) e applicativi clinico-diagnostici | dati sanitari (art. 9 GDPR) | impatto diretto sulla continuità di cura; ricorso a procedure cartacee |
| `LABORATORIO` | Laboratorio analisi: sistema informativo di laboratorio (LIS) per richieste, campioni e referti | dati sanitari (risultati degli esami) | blocco delle urgenze del pronto soccorso e dei prelievi programmati; un risultato alterato è un rischio diretto per il paziente |

Nel caso ULSS 6 i comunicati ufficiali citano esplicitamente criticità su CUP,
cartelle cliniche informatizzate e laboratorio analisi (5/12/2021: «problemi
persistono [...] il Cup, le Radiologie, il Laboratorio Analisi, i Punti prelievi»;
6/12/2021: il blocco «ha compromesso temporaneamente le attività del laboratorio
analisi»). I tre servizi coprono tre aree distinte: amministrativa (CUP), clinica
(CCE) e diagnostica (LIS).

**Servizio escluso: gestione delle identità e degli accessi (IAM).** In una prima
versione il terzo servizio era l'IAM del personale. È stato sostituito perché
parte dei servizi di identità in sanità è gestita a livello regionale (es.
autenticazione e Fascicolo Sanitario Elettronico), quindi non è un servizio
erogato direttamente dall'azienda, e perché il caso reale non ne documenta il
coinvolgimento. ✍️ Verificare e motivare in relazione.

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
| `LABORATORIO` | ≥ 60 | 2.500 | ≥ 15% | 375 | sì | sì |

Il **bacino di utenti** è la base della percentuale: per il CUP gli utenti medi
giornalieri del servizio, per la CCE gli operatori sanitari abilitati, per il laboratorio i
pazienti con esami in corso in un giorno medio. ✍️ Valori ipotetici da motivare.

Implementazione: `SignificanceEvaluationService.apply()`; valori in
`V5__soglie_percentuali.sql` e `V6__laboratorio_analisi.sql`; modificabili a runtime dall'interfaccia (sezione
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
- **Laboratorio analisi - 60 minuti e 15% dei pazienti con esami in corso.** I
  campioni prelevati si conservano per un tempo limitato e gli esami urgenti del
  pronto soccorso possono essere dirottati verso altre strutture (nel caso reale
  verso l'Azienda ospedaliera): un'interruzione oltre l'ora mette a rischio
  campioni e tempi di refertazione. ✍️
- **Perdita di riservatezza.** Riguarda dati sanitari in tutti e tre i servizi:
  significativa indipendentemente da durata e utenti (fattispecie IS-1). ✍️
- **Perdita di integrità.** Alterazione non autorizzata di dati clinici, di
  prenotazione o di risultati di laboratorio con impatto verso l'esterno (un referto
  alterato può portare a una diagnosi o terapia errata): significativa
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
