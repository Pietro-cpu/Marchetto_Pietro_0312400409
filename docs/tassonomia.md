# Tassonomia: fonti, modello, conteggi

> **Da completare a cura dello studente prima della consegna** (sezioni segnate con ✍️):
> verifica della tassonomia vigente alla data di consegna e tabella delle discrepanze.

## Fonti caricate

| `taxonomyId` | Atto | Allegato | Applicabile dal | Acquisita il | File dati | Documento ufficiale allegato |
|---|---|---|---|---|---|---|
| `NIS-ESSENZIALI-2025` | Determinazione ACN n. 379907 del 19/12/2025 | Allegato 4 | 2026-01-15 | 2026-12-08 | `taxonomies/official/nis/nis-essential-379907-2025.json` | `Allegato-4-v2.pdf` |
| `NIS-IMPORTANTI-2025` | Determinazione ACN n. 379907 del 19/12/2025 | Allegato 3 | 2026-01-15 | 2026-12-08 | `taxonomies/official/nis/nis-important-379907-2025.json` | `Allegato-3-v2.pdf` |
| `LEGGE-90-2024-2026` | Determinazione ACN del 9/2/2026 (L. 90/2024), GU n. 39 del 17/2/2026 | Allegato A | 2026-02-17 | 2026-11-28 | `taxonomies/official/nis/law-90-2024-2026.json` | `Determinazione-ACN-2026-02-09-Allegato-A.pdf` (stampa GU del 28/11/2026) |
| `DPCM-111-2025-ICP` | DPCM 4 giugno 2025, n. 111 | Tabella 1 | 2025-08-16 | 2026-12-08 | `taxonomies/official/dpcm-111/dpcm-111-2025.json` | `dpcm-111-2025.pdf` |
| `acn` v1 (MISP) | Tassonomia cyber ACN, formato MISP machinetag | — | — | 2026-12-05 | `taxonomies/misp/acn-machinetag.json` | sorgente: repository MISP/misp-taxonomies |

L'URL di ogni fonte e l'hash SHA-256 del file importato sono salvati nel database
(`normative_taxonomy_versions.source_url`, `source_sha256`) ed esposti da
`GET /api/normative-taxonomies/{taxonomyId}/counts`.

✍️ **Verifica di vigenza.** Prima della consegna, controllare sul portale ACN che le
determinazioni indicate siano ancora quelle vigenti e annotare qui la data della verifica.
Se è stata pubblicata una nuova versione: aggiungere un nuovo file JSON con un nuovo
`taxonomyId` (la versione precedente resta nel database, insieme alle classificazioni
storiche che la usano) e allegare il nuovo PDF.

## Tassonomia di classificazione e caratterizzazione facoltativa

**Classificazione (obbligatoria, una voce).** Le tassonomie normative sono tutte
caricate come dati; quelle utilizzabili per classificare sono scelte
dall'impostazione `nis2.classification.taxonomies` (`application.properties`,
oppure variabile d'ambiente `CLASSIFICATION_TAXONOMIES`). Valore attuale:
`DPCM-111-2025-ICP`. Una classificazione su una tassonomia non ammessa è
rifiutata (HTTP 422); l'interfaccia mostra solo quelle ammesse e la vista
"Tassonomie ACN" indica quale è in uso. Per tornare alle voci NIS basta impostare
`NIS-ESSENZIALI-2025` (o elencarne più di una separate da virgola).

✍️ **Punto da chiarire con il relatore.** La Tabella 1 del DPCM 111/2025 riguarda
gli incidenti con impatto sui beni ICT dei soggetti inclusi nel **Perimetro di
sicurezza nazionale cibernetica** (le voci parlano di «soggetto incluso nel
perimetro» e rinviano all'allegato B del DPCM). Gli obblighi gestiti
dall'applicazione (pre-notifica 24 h, notifica 72 h, relazione finale) sono quelli
NIS dell'art. 25 del D.Lgs. 138/2024, per i quali la determinazione ACN 379907/2025
definisce le voci IS-1…IS-4 (Allegati 3 e 4). La scelta è quindi provvisoria e
reversibile.

La vista "Tassonomie" dell'interfaccia mostra solo le tassonomie in uso: quella
ammessa per la classificazione e la Tassonomia Cyber ACN. Le altre restano nel
database (versioni, conteggi, discrepanze) e tornano visibili se vengono ammesse
dall'impostazione.

La guida ACN *La Tassonomia Cyber dell'ACN* v2.0 è allegata come
`taxonomies/misp/ACN_Tassonomia_Cyber_CLEAR-v2.0.pdf` (TLP:CLEAR).

**Descrizioni brevi.** Per ogni voce `ICP-A-n` è disponibile una descrizione breve,
redatta dall'autore, in `taxonomies/summaries/dpcm-111-2025-icp.json`: compare
nelle tendine accanto al codice, insieme al testo ufficiale. Non è testo
normativo: nella classificazione e nei documenti viene copiato solo il testo
ufficiale.

**Caratterizzazione con la Tassonomia Cyber ACN (facoltativa, più attributi).**
La TC-ACN v2.0 (novembre 2025, 219 attributi in 21 predicati) è pubblicata in
formato JSON nel repository MISP indicato dalla guida ACN
(`github.com/MISP/misp-taxonomies`, file `acn/machinetag.json`); il file caricato è
`taxonomies/misp/acn-machinetag.json` (21 predicati e 219 valori, gli stessi 219
attributi indicati dalla guida). L'incidente può essere descritto con uno o
più attributi (tabella `incident_cyber_tags`, API
`GET/PUT /api/incidents/{id}/cyber-tags`), che confluiscono come machinetag MISP
(es. `acn:impact="..."`) nel campo facoltativo *Caratterizzazione Tassonomia Cyber
ACN* di notifica e relazione finale. È facoltativa perché la guida la presenta come
linguaggio comune per lo scambio di informazioni, non come requisito della notifica.
✍️ Verificare che la versione del file caricato coincida con quella pubblicata alla
data di consegna.

## Modello dati e versionamento

- Ogni file JSON è una **versione** identificata da `taxonomyId`; le versioni sono
  immutabili: un file con `taxonomyId` già presente viene ignorato. Se il file è
  stato modificato dopo l'importazione (SHA-256 diverso da `source_sha256`) l'avvio
  registra un avviso e la risposta di `POST /api/normative-taxonomies/reload` lo segnala:
  una correzione richiede un nuovo `taxonomyId` oppure, in sviluppo, un database vuoto.
- Struttura a due livelli: **categoria** (`normative_taxonomy_categories`) → **voce**
  (`normative_taxonomy_entries`). La classificazione dell'incidente si fa su una voce.
- La classificazione memorizza `taxonomy_id` + `entry_code` e una **copia del testo**
  della voce (`description_snapshot`): se la tassonomia cambia, le classificazioni
  storiche restano leggibili così come erano.
- Aggiornabile senza modifiche al codice: basta depositare un nuovo file nella cartella
  configurata da `nis2.taxonomy.official-location` (anche fuori dal jar, `file:...`).

Formato del file:

```json
{
  "taxonomyId": "NIS-ESSENZIALI-2025",
  "title": "...", "sourceDocument": "...", "publication": "...",
  "effectiveDate": "2026-01-15", "annex": "Allegato 4",
  "sourceUrl": "https://...", "acquiredAt": "2026-12-08",
  "categories": [
    { "categoryCode": "NIS-ESS-INC", "name": "...", "sortOrder": 1,
      "entries": [ { "entryCode": "IS-1", "description": "...", "sortOrder": 1 } ] }
  ]
}
```

Il caricatore rifiuta file senza campi obbligatori, categorie senza voci e codici voce
duplicati; ogni file è importato in una transazione separata.

## Query di conteggio

Query: [`query-conteggio.sql`](query-conteggio.sql). Output su PostgreSQL 16 dopo
il caricamento all'avvio:

```
     taxonomy_id     | acquired_at | categorie | voci
---------------------+-------------+-----------+------
 DPCM-111-2025-ICP   | 2026-12-08  |         5 |   20
 LEGGE-90-2024-2026  | 2026-11-28  |         1 |    3
 NIS-ESSENZIALI-2025 | 2026-12-08  |         1 |    4
 NIS-IMPORTANTI-2025 | 2026-12-08  |         1 |    3

 namespace | source_version | predicati | valori
-----------+----------------+-----------+--------
 acn       |              1 |        21 |    219
```

La coincidenza fra conteggio della query, valori dichiarati e file sorgente è
verificata dal test `TaxonomyLoadingTest`.

✍️ Confrontare questi numeri con i documenti ufficiali allegati (es. Allegato 4: voci
IS-1…IS-4) e riportarlo in relazione.

## Tabella delle discrepanze

La struttura è in tabella `taxonomy_discrepancies` (una riga per voce ufficiale):

```
POST /api/normative-taxonomies/{taxonomyId}/discrepancies/initialize   crea le righe
GET  /api/normative-taxonomies/{taxonomyId}/discrepancies              elenco
PUT  /api/normative-taxonomies/{taxonomyId}/discrepancies/{id}         compila una riga
```

✍️ **Da compilare.** Per ogni categoria ufficiale che non si mappa direttamente sul
modello adottato vanno indicati voce di origine, adattamento scelto e motivazione.
Spunti già emersi nel progetto, da valutare e motivare:

| Voce di origine | Discrepanza | Adattamento nel modello | Motivazione (da sviluppare) |
|---|---|---|---|
| DPCM 111/2025, Tabella 1 | Il file originale non ha codici di categoria | Assegnati codici sintetici `ICP-CAT-1…5` | Serve un identificativo stabile per la categoria; le voci mantengono i codici ufficiali `ICP-A-n` |
| Tutte le tassonomie normative | Le fonti hanno un solo livello (elenco di voci IS-n) | Introdotta una categoria unica per file | Uniformità del modello a due livelli con il DPCM |
| Tassonomia cyber ACN (MISP) | Struttura predicato/valore multi-dimensionale (impatto, causa, vettore…) | Caricata separatamente; usata solo come caratterizzazione facoltativa (`incident_cyber_tags`) | La classificazione richiesta dalla notifica è su una sola voce; la tassonomia cyber descrive dimensioni ulteriori |
| DPCM 111/2025, voci `ICP-A-n` | Il testo ufficiale è lungo e alcune voci (ICP-A-2, 3, 4, 10) differiscono solo nell'ultima parte | Descrizioni brevi in un file separato (`taxonomies/summaries/dpcm-111-2025-icp.json`), mostrate nelle tendine | Il file ufficiale resta identico alla fonte (stesso SHA-256) e la classificazione copia il testo ufficiale, non la descrizione breve |
| Allegato 3, `IS-3` | L'allegato ufficiale (soggetti importanti) usa «SL **stabiliti** ai sensi della misura DE.CM-01», l'Allegato 4 (essenziali) e la *Guida alla lettura* ACN usano «SL **definiti**» | Riportato il testo letterale di ciascun allegato (in una prima versione del file dati l'Allegato 3 riportava erroneamente «definiti»; corretto dopo il confronto con il PDF) | La voce è copiata nella classificazione (`description_snapshot`) e nei documenti trasmessi: deve coincidere con il documento ufficiale, anche dove la differenza è solo lessicale |
| Allegato A L. 90, `IS-2` e `IS-3` | Rispetto agli Allegati 3/4: «dati» invece di «dati digitali» in IS-2; «SL stabiliti dal soggetto» invece del rinvio alla misura DE.CM-01 in IS-3; «Il soggetto» invece di «Il soggetto NIS» | Versione separata (`LEGGE-90-2024-2026`) con il testo letterale | L'art. 1, comma 2 della determinazione dichiara la tassonomia coerente con gli incidenti significativi di base NIS: il modello non le fonde, così la classificazione indica la fonte esatta |
| `IS-4` (solo soggetti essenziali) | Non presente per i soggetti importanti | Nessuno: le versioni restano separate | Il contesto dichiarato è un soggetto essenziale |
