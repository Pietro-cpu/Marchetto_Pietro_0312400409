# Traccia di esecuzione: riclassificazione tardiva

Generata da `LateReclassificationScenarioTest`.

Incidente: `7c284687-dc0a-4e18-b421-14f96eba82eb`

## Prima della riclassificazione

Stato incidente: **UNDER_ASSESSMENT** - classificazione corrente: **NIS-ESSENZIALI-2025 / IS-3**

| Adempimento | Stato | Versione | Id versione | Finalizzata | Trasmessa | Classif. nel documento | SHA-256 | Integrità |
|---|---|:-:|---|:-:|:-:|:-:|---|:-:|
| PRE_NOTIFICATION | TRANSMITTED | 1 | `feddba9e-b56a-4e93-a305-a92151088f02` | no | no | IS-3 | `eb717281ec66c456…` | ok |
| PRE_NOTIFICATION | TRANSMITTED | 2 | `e2d62519-eb0b-410c-a315-898dd444ecb0` | sì | **sì** | IS-3 | `eb717281ec66c456…` | ok |
| NOTIFICATION_72H | TRANSMITTED | 1 | `4f0e861c-5fa2-4fea-b934-00f03d971976` | no | no | IS-3 | `ab8b4c2fb40817aa…` | ok |
| NOTIFICATION_72H | TRANSMITTED | 2 | `53db41a4-bf59-49a2-b1ab-e29e1fac1539` | sì | **sì** | IS-3 | `ab8b4c2fb40817aa…` | ok |

## Evento di riclassificazione

| Campo | Valore |
|---|---|
| id | `6222fd81-a0a0-4b53-9880-4d4e2e154dd1` |
| da | NIS-ESSENZIALI-2025 / IS-3 |
| a | NIS-ESSENZIALI-2025 / IS-1 |
| momento | 2026-12-26T11:26:44.074161332Z |
| motivazione | L'analisi forense del 3° giorno ha rilevato l'esfiltrazione di referti clinici verso un server esterno prima della cifratura: l'evento comporta perdita di riservatezza di dati sanitari. |
| dopo notifica 72h | true |
| versione notifica trasmessa | `53db41a4-bf59-49a2-b1ab-e29e1fac1539` |

## Dopo la riclassificazione

Stato incidente: **UNDER_ASSESSMENT** - classificazione corrente: **NIS-ESSENZIALI-2025 / IS-1**

| Adempimento | Stato | Versione | Id versione | Finalizzata | Trasmessa | Classif. nel documento | SHA-256 | Integrità |
|---|---|:-:|---|:-:|:-:|:-:|---|:-:|
| PRE_NOTIFICATION | TRANSMITTED | 1 | `feddba9e-b56a-4e93-a305-a92151088f02` | no | no | IS-3 | `eb717281ec66c456…` | ok |
| PRE_NOTIFICATION | TRANSMITTED | 2 | `e2d62519-eb0b-410c-a315-898dd444ecb0` | sì | **sì** | IS-3 | `eb717281ec66c456…` | ok |
| NOTIFICATION_72H | TRANSMITTED | 1 | `4f0e861c-5fa2-4fea-b934-00f03d971976` | no | no | IS-3 | `ab8b4c2fb40817aa…` | ok |
| NOTIFICATION_72H | TRANSMITTED | 2 | `53db41a4-bf59-49a2-b1ab-e29e1fac1539` | sì | **sì** | IS-3 | `ab8b4c2fb40817aa…` | ok |

## A chiusura (relazione finale trasmessa)

Stato incidente: **CLOSED** - classificazione corrente: **NIS-ESSENZIALI-2025 / IS-1**

| Adempimento | Stato | Versione | Id versione | Finalizzata | Trasmessa | Classif. nel documento | SHA-256 | Integrità |
|---|---|:-:|---|:-:|:-:|:-:|---|:-:|
| PRE_NOTIFICATION | TRANSMITTED | 1 | `feddba9e-b56a-4e93-a305-a92151088f02` | no | no | IS-3 | `eb717281ec66c456…` | ok |
| PRE_NOTIFICATION | TRANSMITTED | 2 | `e2d62519-eb0b-410c-a315-898dd444ecb0` | sì | **sì** | IS-3 | `eb717281ec66c456…` | ok |
| NOTIFICATION_72H | TRANSMITTED | 1 | `4f0e861c-5fa2-4fea-b934-00f03d971976` | no | no | IS-3 | `ab8b4c2fb40817aa…` | ok |
| NOTIFICATION_72H | TRANSMITTED | 2 | `53db41a4-bf59-49a2-b1ab-e29e1fac1539` | sì | **sì** | IS-3 | `ab8b4c2fb40817aa…` | ok |
| FINAL_REPORT | TRANSMITTED | 1 | `97e9d24d-29c5-47f8-972f-8016e2559463` | no | no | IS-1 | `e546305701f2ed15…` | ok |
| FINAL_REPORT | TRANSMITTED | 2 | `a90b80b1-d1c0-436c-89e3-935c818a866c` | sì | **sì** | IS-1 | `e546305701f2ed15…` | ok |

