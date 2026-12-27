# Scenario simulato: ransomware sui sistemi clinici

Scenario coerente con il contesto dichiarato (azienda sanitaria, soggetto
essenziale), percorribile per intero senza accedere a sistemi o dati reali: tutti i
dati sono fittizi e la trasmissione al CSIRT Italia è simulata (registrazione dell'invio).

## Storia

| Tempo | Evento | Azione nell'applicazione |
|---|---|---|
| T0 | Il SOC rileva la cifratura dei server della cartella clinica elettronica | registrazione incidente: `SISTEMI_CLINICI`, 95 min di fermo, 2.400 operatori su 3.000 |
| T0 + 20' | Presa di conoscenza | `awareAt`: decorrono 24h e 72h |
| | Valutazione: 95 ≥ 30 min **e** 80% ≥ 10% degli operatori → significativo | "Valuta significatività", "Attiva flusso di notifica" |
| | Classificazione iniziale **ICP-A-1** (infezione: esecuzione di codice malevolo) | pannello "Classificazione" |
| < 24h | Pre-notifica: referente, sintesi, sospetto atto malevolo, impatto transfrontaliero | compila, finalizza, registra trasmissione |
| < 72h | Notifica: gravità ALTA, valutazione dell'impatto, IoC; referente e sintesi riusati dalla pre-notifica | compila, finalizza, registra trasmissione |
| Giorno 3 | L'analisi forense rileva l'esfiltrazione di referti prima della cifratura | riclassificazione **ICP-A-1 → ICP-A-19** (esfiltrazione) con motivazione |
| | La notifica 72h trasmessa resta invariata (stessa versione, stesso hash, classificazione ICP-A-1) | pannello "Traccia" |
| < 1 mese dalla notifica | Relazione finale: causa, misure di attenuazione, descrizione dettagliata; espone classificazione precedente, nuova, momento e motivazione | compila, finalizza, trasmetti; incidente chiuso |

## Confronto con la cronologia del caso reale ✍️

Lo scenario è ispirato all'attacco all'Azienda ULSS 6 Euganea; dai comunicati ufficiali:

| Data | Fatto (fonte) |
|---|---|
| 3/12/2021, ore 03:00 | Un malware blocca tutti i sistemi informativi aziendali (comunicato del 5/12/2021) |
| 5-6/12/2021 | Criticità su pronto soccorso, CUP, cartelle cliniche informatizzate, laboratorio, radiologie; ricorso al supporto cartaceo (comunicati del 5 e 6/12/2021) |
| 15/1/2022, ore 23:20 | Pubblicazione dei dati da parte degli attaccanti; fino ad allora «non sussisteva alcuna certezza» dell'esfiltrazione (comunicato del 16/1/2022) |
| 20/1/2022 | Sequestro del sito dei criminali (LockBit 2.0) (comunicato del 20/1/2022) |

Nel caso reale l'evidenza dell'esfiltrazione arriva circa 43 giorni dopo l'attacco,
cioè dopo il termine ordinario della relazione finale (un mese dalla notifica delle
72 ore). L'art. 25, comma 5, lettera e) del D.Lgs. 138/2024 prevede però che, se
l'incidente è ancora in corso, si trasmetta una relazione mensile sui progressi e la
relazione finale entro un mese dalla conclusione della gestione dell'incidente.

Lo scenario simulato anticipa la scoperta al giorno 3, quindi **dopo** la notifica
delle 72 ore e **prima** della relazione finale: è il caso richiesto dalla traccia
(riclassificazione tardiva) e quello gestito dall'applicazione. Le relazioni
intermedie e mensili non sono implementate (limite dichiarato del progetto).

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
