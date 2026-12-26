# Matrice dei campi obbligatori per adempimento

> File generato da `RequiredFieldMatrix.toMarkdown()`: non modificare a mano.
> Rigenerare con `mvn test -Dmatrix.update=true`.

Legenda: **O** = obbligatorio, **F** = facoltativo, **-** = non previsto.

| Campo | Descrizione | Origine | Tipo | Pre-notifica (24h) | Notifica (72h) | Relazione finale (1 mese) |
|---|---|---|---|:-:|:-:|:-:|
| `incidentTitle` | Titolo dell'incidente | Scheda incidente | TEXT | O | O | O |
| `affectedService` | Servizio critico coinvolto | Scheda incidente | TEXT | O | O | O |
| `detectedAt` | Data e ora di rilevamento | Scheda incidente | DATETIME | O | O | O |
| `awareAt` | Data e ora di presa di conoscenza | Scheda incidente | DATETIME | O | O | O |
| `affectedUsers` | Utenti impattati | Scheda incidente | INTEGER | F | O | O |
| `outageMinutes` | Durata dell'interruzione (minuti) | Scheda incidente | INTEGER | F | O | O |
| `taxonomyId` | Tassonomia di riferimento | Classificazione | TEXT | F | O | O |
| `taxonomyEntryCode` | Codice categoria della tassonomia | Classificazione | TEXT | F | O | O |
| `taxonomyEntryDescription` | Descrizione della categoria | Classificazione | TEXT | F | O | O |
| `cyberTags` | Caratterizzazione Tassonomia Cyber ACN | Classificazione | TEXT | - | F | F |
| `contactName` | Referente della notifica | Operatore | TEXT | O | O | O |
| `contactEmail` | E-mail del referente | Operatore | EMAIL | O | O | O |
| `contactPhone` | Telefono del referente | Operatore | TEXT | F | F | F |
| `summary` | Descrizione sintetica dell'evento | Operatore | TEXT | O | O | O |
| `suspectedMalicious` | Sospetto atto illegittimo o malevolo | Operatore | BOOLEAN | O | O | O |
| `crossBorderImpact` | Possibile impatto transfrontaliero | Operatore | BOOLEAN | O | O | O |
| `severity` | Valutazione di gravità | Operatore | CHOICE | F | O | O |
| `impactAssessment` | Valutazione dell'impatto | Operatore | TEXT | - | O | O |
| `indicatorsOfCompromise` | Indicatori di compromissione (IoC) | Operatore | TEXT | - | F | F |
| `mitigationMeasures` | Misure di attenuazione adottate e in corso | Operatore | TEXT | - | F | O |
| `detailedDescription` | Descrizione dettagliata dell'incidente | Operatore | TEXT | - | - | O |
| `rootCause` | Tipo di minaccia o causa di fondo | Operatore | TEXT | - | - | O |
| `crossBorderDetails` | Dettagli dell'impatto transfrontaliero | Operatore | TEXT | - | - | F |

- PRE_NOTIFICATION: 9 campi obbligatori
- NOTIFICATION_72H: 16 campi obbligatori
- FINAL_REPORT: 19 campi obbligatori
