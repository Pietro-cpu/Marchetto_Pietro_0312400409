# Architettura

## Vista d'insieme

```mermaid
flowchart TB
    subgraph Browser
        UI["Interfaccia web<br/>index.html + app.js (vanilla JS)"]
    end

    subgraph App["Spring Boot 4 (Java 21) - jar eseguibile"]
        direction TB
        C["Controller REST<br/>controller/*"]
        EH["GlobalExceptionHandler<br/>(RFC 9457 problem+json)"]
        S["Service<br/>regole di dominio e transazioni"]
        V["validation/*<br/>catalogo campi, validatore, matrice"]
        X["DocumentExportService<br/>PDF (OpenPDF) / JSON"]
        R["Repository<br/>Spring Data JPA"]
        E["Entity JPA<br/>(Hibernate, ddl-auto=validate)"]
        I["TaxonomyInitializer<br/>caricamento dati all'avvio"]
    end

    subgraph Dati
        DB[("PostgreSQL<br/>schema Flyway V1-V5<br/>trigger di immutabilità")]
        F["taxonomies/**/*.json<br/>file dati delle tassonomie"]
    end

    UI -- "HTTP/JSON" --> C
    C --> S
    C -.-> EH
    S --> V
    S --> X
    S --> R
    R --> E
    E --> DB
    I --> S
    I --> F
```

## Livelli

| Livello | Package | Responsabilità | Non fa |
|---|---|---|---|
| Presentazione | `static/` | moduli, visualizzazione di stato e errori | nessuna regola di dominio: i campi del modulo arrivano da `GET /form` |
| Controller | `controller` | mappatura HTTP, validazione sintattica dei DTO (`@Valid`), formato delle risposte | logica di business, accesso diretto ai repository (eccezione: `SignificanceRuleController`, CRUD semplice) |
| Service | `service` | regole di dominio: significatività, ciclo di vita dei documenti, riclassificazione, termini, transazioni | conoscere HTTP |
| Validazione | `validation` | catalogo dei campi per adempimento e validazione lato server | persistenza |
| Repository | `repository` | accesso ai dati, query di conteggio | regole |
| Entity | `entity` | mappatura delle tabelle, vincoli di immutabilità (`@Immutable`, `updatable=false`) | — |

## Flusso principale

```mermaid
sequenceDiagram
    actor O as Operatore
    participant UI
    participant API as Controller
    participant SIG as SignificanceEvaluationService
    participant DOC as ObligationDocumentService
    participant VAL as ObligationDocumentValidator
    participant DB

    O->>UI: registra incidente
    UI->>API: POST /api/incidents
    O->>UI: attiva flusso di notifica
    UI->>API: POST /incidents/{id}/obligation-documents
    API->>DOC: createForIncident
    DOC->>SIG: evaluateAndRecord
    alt sotto soglia
        DOC-->>UI: 422 Flusso di notifica non attivato
    else significativo
        DOC->>DB: 3 documenti DRAFT (termini 24h, 72h)
    end
    O->>UI: compila e salva bozza
    UI->>API: POST /obligation-documents/{id}/drafts
    API->>VAL: validateDraft (campi previsti, tipi)
    API->>DB: nuova versione + SHA-256
    O->>UI: finalizza
    API->>VAL: validateForFinalization (campi obbligatori)
    API->>DB: versione finalizzata, stato FINALIZED
    O->>UI: registra trasmissione
    API->>DB: TRANSMITTED, transmitted_version_id
```

## Stati del documento di adempimento

```mermaid
stateDiagram-v2
    [*] --> DRAFT: attivazione del flusso
    DRAFT --> DRAFT: salva bozza (nuova versione)
    DRAFT --> FINALIZED: finalizza (validazione completa)
    FINALIZED --> TRANSMITTED: registra trasmissione<br/>(adempimento precedente già trasmesso)
    TRANSMITTED --> [*]
```

## Deploy

**Artefatto.** `./mvnw clean package` produce un jar eseguibile autosufficiente
(Tomcat incorporato, interfaccia web servita come risorsa statica).

**Database.** PostgreSQL. Lo schema non è creato da Hibernate ma da Flyway
(`db/migration/common` + `db/migration/postgresql`): all'avvio vengono applicate
solo le migrazioni mancanti; Hibernate verifica che le entità corrispondano
(`ddl-auto=validate`) e in caso contrario l'avvio fallisce.

**Configurazione.** Credenziali e porta tramite variabili d'ambiente (`DB_URL`,
`DB_USERNAME`, `DB_PASSWORD`, `PORT`): nessun segreto nel repository.

**Tassonomie.** Per aggiornare le tassonomie in esercizio senza ricompilare si
imposta `nis2.taxonomy.official-location=file:/percorso/taxonomies/*.json` e si
deposita il nuovo file; il caricamento avviene al riavvio o con
`POST /api/normative-taxonomies/reload`.

**Esempio di esecuzione come servizio (Linux, systemd):**

```ini
[Unit]
Description=NIS2 Incident Management
After=postgresql.service

[Service]
User=nis2
Environment=DB_URL=jdbc:postgresql://localhost:5432/nis2db
Environment=DB_USERNAME=nis2
EnvironmentFile=/etc/nis2/secrets.env
ExecStart=/usr/bin/java -jar /opt/nis2/nis2-management.jar
Restart=on-failure

[Install]
WantedBy=multi-user.target
```

**Limiti noti dell'ambiente di progetto.** Non sono implementati autenticazione,
autorizzazione e TLS (fuori dal perimetro della traccia): in un deploy reale
l'applicazione va posta dietro un reverse proxy HTTPS e protetta con Spring Security
(ruoli operatore / responsabile). La trasmissione al CSIRT Italia è simulata
(registrazione dell'invio), coerentemente con il vincolo di non accedere a sistemi reali.
