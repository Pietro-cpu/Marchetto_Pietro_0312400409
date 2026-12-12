# Scenario simulato: ransomware sui sistemi clinici

Scenario coerente con il contesto dichiarato (azienda sanitaria, soggetto
essenziale), percorribile per intero senza accedere a sistemi o dati reali: tutti i
dati sono fittizi e la trasmissione al CSIRT Italia è simulata (registrazione dell'invio).

## Storia

| Tempo | Evento | Azione nell'applicazione |
|---|---|---|
| T0 | Il SOC rileva la cifratura dei server della cartella clinica elettronica | registrazione incidente: `SISTEMI_CLINICI`, 95 min di fermo, 140 operatori |
| T0 + 20' | Presa di conoscenza | `awareAt`: decorrono 24h e 72h |
| | Valutazione: 95 ≥ 30 min, 140 ≥ 20 utenti → significativo | "Valuta significatività", "Attiva flusso di notifica" |
| | Classificazione iniziale **IS-3** (violazione dei livelli di servizio) | pannello "Classificazione" |
| < 24h | Pre-notifica: referente, sintesi, sospetto atto malevolo, impatto transfrontaliero | compila, finalizza, registra trasmissione |
| < 72h | Notifica: gravità ALTA, valutazione dell'impatto, IoC; referente e sintesi riusati dalla pre-notifica | compila, finalizza, registra trasmissione |
| Giorno 3 | L'analisi forense rileva l'esfiltrazione di referti prima della cifratura | riclassificazione **IS-3 → IS-1** con motivazione |
| | La notifica 72h trasmessa resta invariata (stessa versione, stesso hash, classificazione IS-3) | pannello "Traccia" |
| < 1 mese dalla notifica | Relazione finale: causa, misure di attenuazione, descrizione dettagliata; espone classificazione precedente, nuova, momento e motivazione | compila, finalizza, trasmetti; incidente chiuso |

## Come eseguirlo

1. **Test automatico** (nessun prerequisito):

   ```bash
   ./mvnw test -Dtest=LateReclassificationScenarioTest
   ```

   Produce `target/scenario-traces/riclassificazione-tardiva.md` con stato, identificativi
   di versione e hash di ogni documento prima della riclassificazione, dopo di essa e a chiusura.

2. **Script sull'applicazione in esecuzione** (PostgreSQL):

   ```bash
   ./scripts/scenario-demo.sh
   ```

   Salva in `scenario-output/` i PDF e i JSON dei tre adempimenti e l'audit trail
   prima e dopo la riclassificazione.

3. **Interfaccia web**: seguire la colonna "Azione" della tabella.

## Cosa dimostra

- l'attivazione del flusso dipende dai criteri di significatività;
- i dati sono riusati fra adempimenti (scheda incidente, classificazione, campi della
  pre-notifica proposti nella notifica);
- la finalizzazione richiede i campi obbligatori dell'adempimento;
- la trasmissione segue l'ordine pre-notifica → notifica → relazione finale;
- dopo una riclassificazione tardiva i documenti trasmessi restano immutati e la
  relazione finale espone lo storico;
- dopo la finalizzazione della relazione finale la classificazione non è più modificabile.
