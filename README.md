# NIS2 Incident Management

Web application full stack in Java per la redazione e la gestione delle notifiche
di incidente significativo da trasmettere al CSIRT Italia (D.Lgs. 138/2024,
recepimento della direttiva NIS2), con classificazione vincolata alla tassonomia ACN.

Project Work - CdS Informatica per le Aziende Digitali (L-31), traccia PW 29.

## Funzionalità

| Requisito della traccia | Dove si trova |
|---|---|
| Criteri di significatività come regole che attivano il flusso | `SignificanceEvaluationService`, `V5__soglie_percentuali.sql`, `V6__laboratorio_analisi.sql`, [docs/contesto-e-criteri.md](docs/contesto-e-criteri.md) |
| Tre adempimenti con bozze e riuso dei dati | `ObligationDocumentService`, `DocumentContentAssembler`, UI "Adempimenti" |
| Validazione differenziata per adempimento | `validation/ObligationField` (catalogo), `ObligationDocumentValidator` |
| Matrice campi/adempimento generata dal codice | `RequiredFieldMatrix` → [docs/matrice-campi-obbligatori.md](docs/matrice-campi-obbligatori.md) |
| PDF e JSON dei documenti | `DocumentExportService`, `GET /api/obligation-documents/{id}/export?format=pdf\|json` |
| Tassonomia versionabile caricata a dati | `taxonomies/**/*.json`, `NormativeTaxonomyJsonImportService`, [docs/tassonomia.md](docs/tassonomia.md) |
| Tassonomia di classificazione configurabile (DPCM 111/2025) e caratterizzazione facoltativa TC-ACN | `ClassificationPolicy`, `nis2.classification.taxonomies`, `IncidentCyberTagService`, `V9`, [docs/tassonomia.md](docs/tassonomia.md) |
| Modifica tracciata dei dati dell'incidente | `IncidentService.update`, `IncidentChange` (storico append-only, `V7`, trigger `V8`), UI "Modifica dati" |
| Riclassificazione tardiva con documenti immutabili | `IncidentClassificationService`, `ObligationDocumentVersion` (@Immutable, SHA-256), trigger `V3` |
| ER, data dictionary, architettura, decisioni | [docs/](docs/) |
| Scenario simulato | [docs/scenario-simulato.md](docs/scenario-simulato.md), `scripts/scenario-demo.sh` |

## Requisiti

- Java 21
- Maven 3.9+ (oppure il wrapper incluso `./mvnw`)
- PostgreSQL 14+ (per l'esecuzione; i test usano H2 in memoria e non richiedono PostgreSQL)

## Avvio

1. Creare un database vuoto:

   ```sql
   CREATE DATABASE nis2db;
   ```

   Lo schema viene creato da Flyway al primo avvio. Se il database contiene già
   tabelle create dalle versioni precedenti del progetto (`ddl-auto=update`),
   eliminarlo e ricrearlo vuoto.

2. Impostare le credenziali (valori predefiniti: `localhost:5432/nis2db`, utente
   e password `postgres`):

   | Variabile | Significato |
   |---|---|
   | `DB_URL` | URL JDBC, es. `jdbc:postgresql://localhost:5432/nis2db` |
   | `DB_USERNAME` | utente del database |
   | `DB_PASSWORD` | password del database |
   | `PORT` | porta HTTP (predefinita 8080) |

   In Eclipse: *Run Configurations → Environment*.

3. Avviare:

   ```bash
   ./mvnw spring-boot:run
   ```

   oppure costruire ed eseguire il jar:

   ```bash
   ./mvnw clean package
   java -jar target/nis2-management-0.0.1-SNAPSHOT.jar
   ```

4. Aprire <http://localhost:8080>.

All'avvio vengono caricate automaticamente le tassonomie presenti in
`src/main/resources/taxonomies/` (le versioni già presenti vengono ignorate).

## Test

```bash
./mvnw test
```

67 test, nessuna dipendenza esterna. Producono anche:

- `target/scenario-traces/riclassificazione-tardiva.md`: traccia dello scenario
  con stato, identificativi di versione e hash dei documenti prima e dopo la
  riclassificazione;
- la verifica che `docs/matrice-campi-obbligatori.md` e `docs/data-dictionary.md`
  coincidano con quanto generato da codice e database.

Dopo una modifica al catalogo dei campi o al DDL, rigenerare i documenti:

```bash
./mvnw test -Dmatrix.update=true -Ddictionary.update=true
```

## Scenario dimostrativo

Con l'applicazione in esecuzione (richiede `curl` e `jq`; su Windows Git Bash):

```bash
./scripts/scenario-demo.sh http://localhost:8080
```

Percorre l'intero flusso e salva PDF, JSON e audit trail in `scenario-output/`.

## Configurazione

| Proprietà | Predefinito | Uso |
|---|---|---|
| `nis2.taxonomy.official-location` | `classpath*:taxonomies/official/**/*.json` | posizione dei file delle tassonomie normative; può puntare al file system (`file:/opt/nis2/taxonomies/*.json`) per aggiornarle senza ricompilare |
| `nis2.taxonomy.misp-location` | `classpath:taxonomies/misp/acn-machinetag.json` | file della tassonomia cyber ACN (formato MISP) |
| `nis2.taxonomy.misp-acquired-at` | `2026-12-05T00:00:00` | data di acquisizione della copia MISP |
| `nis2.taxonomy.import-on-startup` | `true` | caricamento automatico all'avvio |

## API principali

| Metodo | Percorso | Descrizione |
|---|---|---|
| `POST` | `/api/incidents` | registra un incidente |
| `PUT` | `/api/incidents/{id}` | aggiorna i dati (fino alla chiusura) |
| `POST` | `/api/incidents/{id}/evaluate-significance` | valuta i criteri di significatività |
| `POST` | `/api/incidents/{id}/obligation-documents` | attiva il flusso di notifica (422 se sotto soglia) |
| `POST` | `/api/incidents/{id}/classification` | classificazione iniziale (voce della tassonomia) |
| `POST` | `/api/incidents/{id}/reclassifications` | riclassificazione con motivazione |
| `GET` | `/api/incidents/{id}/audit-trail` | stato, versioni, hash e riclassificazioni |
| `GET` | `/api/obligation-documents/{id}/form` | modulo guidato con campi riusati |
| `POST` | `/api/obligation-documents/{id}/drafts` | salva una bozza (nuova versione) |
| `POST` | `/api/obligation-documents/{id}/finalize` | valida e congela il documento |
| `POST` | `/api/obligation-documents/{id}/transmit` | registra la trasmissione |
| `GET` | `/api/obligation-documents/{id}/export?format=pdf\|json` | esporta il documento |
| `GET` | `/api/obligation-fields/matrix` | matrice campi/adempimento |
| `GET` | `/api/normative-taxonomies/{taxonomyId}/counts` | esito della query di conteggio |
| `POST` | `/api/normative-taxonomies/reload` | ricarica i file delle tassonomie |

Gli errori seguono RFC 9457 (`application/problem+json`); gli errori di
validazione dei documenti riportano l'elenco `violations` con campo, codice e messaggio.

## Contesto

Project Work PW 29 (Tema 2 - Privacy e sicurezza aziendale), corso di laurea L-31
Informatica per le aziende digitali, Università Telematica Pegaso.
