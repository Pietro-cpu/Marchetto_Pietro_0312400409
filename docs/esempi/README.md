# Esempi di output

Prodotti eseguendo lo scenario simulato (dati fittizi):

- `pre-notifica.pdf`, `notifica-72h.pdf`, `relazione-finale.pdf`: documenti stampabili
  (versione trasmessa) generati da `scripts/scenario-demo.sh` su PostgreSQL 16;
- `notifica-72h.json`, `relazione-finale.json`: formato strutturato degli stessi documenti.
  La notifica riporta la classificazione IS-3 com'era al momento della trasmissione; la
  relazione finale riporta IS-1 e, in `content.classificationHistory`, il cambiamento
  con momento e motivazione;
- `traccia-riclassificazione-tardiva.md`: traccia di esecuzione del test
  `LateReclassificationScenarioTest` con stato, identificativi di versione e hash dei
  documenti prima e dopo la riclassificazione.

Gli identificativi cambiano a ogni esecuzione.
