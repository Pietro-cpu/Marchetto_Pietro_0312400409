# Registro delle decisioni architetturali

Formato: contesto → alternative valutate → decisione → conseguenze.

## ADR-1 - Contenuto dei documenti: snapshot JSON versionato

**Contesto.** I tre adempimenti hanno campi diversi ma in larga parte sovrapposti;
ogni salvataggio va conservato e il documento trasmesso deve restare identico nel tempo.

| Alternativa | Pro | Contro | Esito |
|---|---|---|---|
| Una tabella per adempimento con una colonna per campo | vincoli SQL per campo, query semplici | tre tabelle quasi uguali; ogni nuovo campo richiede una migrazione; le versioni andrebbero duplicate per tabella | scartata |
| Tabella EAV (documento, campo, valore) | flessibile | tipi persi, query complesse, versione = insieme di righe difficile da rendere immutabile e da firmare con un hash | scartata |
| Event sourcing (ogni modifica di campo è un evento) | storia completa | complessità sproporzionata; la ricostruzione del documento trasmesso richiede di riapplicare eventi | scartata |
| **Snapshot JSON completo per versione + hash SHA-256** | una riga = un documento esattamente com'era; facile da esportare; hash verificabile | validazione in Java invece che in SQL | **scelta** |

**Conseguenze.** La validazione dei campi è nel catalogo `ObligationField`; il JSON
ha chiavi in ordine deterministico, quindi l'hash è riproducibile.

## ADR-2 - Immutabilità dei documenti trasmessi

| Alternativa | Contro | Esito |
|---|---|---|
| Aggiornamento in place con log di audit (es. Hibernate Envers) | il documento corrente è modificabile; la versione trasmessa va ricostruita dal log | scartata |
| Flag `locked` sul documento | l'immutabilità dipende dal codice che controlla il flag; nessuna garanzia sul database | scartata |
| **Versioni append-only: `@Immutable` + colonne `updatable=false` + trigger PostgreSQL + SHA-256** | qualche riga di SQL specifico di PostgreSQL | **scelta** |

**Conseguenze.** La riclassificazione non tocca i documenti: crea un evento in
`incident_reclassifications` che punta alla versione trasmessa della notifica 72h.
La relazione finale incorpora lo storico. Il trigger V3 rifiuta UPDATE e DELETE anche se
eseguiti direttamente in SQL.

## ADR-3 - Caricamento della tassonomia

| Alternativa | Contro | Esito |
|---|---|---|
| Enum Java con le voci | ogni aggiornamento della tassonomia richiede modifica e ricompilazione | scartata |
| INSERT in migrazioni Flyway | aggiornabile senza codice Java, ma mescola dati normativi e schema; il testo ufficiale finisce dentro script SQL | scartata |
| Mappa file → percorso nel codice (soluzione iniziale del progetto) | ogni nuovo file richiede di modificare la mappa | scartata |
| **File JSON in una cartella configurabile, letti all'avvio** | serve un validatore del formato | **scelta** |

**Conseguenze.** Una nuova versione si aggiunge depositando un file; le versioni sono
identificate da `taxonomyId` e convivono nel database.

## ADR-4 - Validazione differenziata e matrice dei campi

| Alternativa | Contro | Esito |
|---|---|---|
| Tre DTO con Bean Validation (`@NotNull` per adempimento) | la matrice andrebbe ricostruita per reflection; il riuso dei dati fra DTO diversi è macchinoso | scartata |
| Gruppi di validazione Jakarta su un unico DTO | i gruppi non esprimono "facoltativo" e "non previsto"; regole sparse fra annotazioni | scartata |
| File JSON Schema per adempimento | regole fuori dal codice ma da tenere allineate a mano con UI e matrice | scartata |
| **Enum `ObligationField` come unica fonte (campo, origine, tipo, obbligatorietà per adempimento)** | — | **scelta** |

**Conseguenze.** Validatore, modulo dell'interfaccia (`GET /form`), matrice
(`RequiredFieldMatrix`) ed export PDF leggono lo stesso catalogo; un test verifica
che la matrice in `docs/` coincida con quella generata.

## ADR-5 - Interfaccia web

| Alternativa | Contro | Esito |
|---|---|---|
| SPA (React/Angular) con build separata | seconda toolchain (Node), build non più "solo Maven" | scartata |
| Template server-side (Thymeleaf) | logica di presentazione mescolata ai controller; le API REST andrebbero comunque esposte | scartata |
| **HTML + JavaScript senza framework, servito da Spring Boot, che consuma solo le API REST** | meno strutturato per interfacce molto grandi | **scelta** |

## ADR-6 - Database dei test

| Alternativa | Contro | Esito |
|---|---|---|
| PostgreSQL locale obbligatorio | build non riproducibile senza un database installato | scartata |
| Testcontainers (PostgreSQL in Docker) | richiede Docker sulla macchina della commissione | scartata |
| **H2 in memoria in modalità PostgreSQL, stesse migrazioni Flyway comuni** | i trigger PostgreSQL (V3) non sono coperti dai test automatici | **scelta** |

**Conseguenze.** `mvn test` funziona senza dipendenze esterne. I trigger V3 sono stati
verificati manualmente su PostgreSQL 16: UPDATE e DELETE vengono rifiutati.

## ADR-7 - Generazione PDF

| Alternativa | Contro | Esito |
|---|---|---|
| JasperReports | template XML separati, dipendenze pesanti | scartata |
| HTML → PDF (Flying Saucer / OpenHTMLtoPDF) | serve un motore di template in più | scartata |
| **OpenPDF (API Java diretta)** | layout scritto in codice | **scelta** |
