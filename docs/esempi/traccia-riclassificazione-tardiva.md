# Traccia di esecuzione: riclassificazione tardiva

Generata da `LateReclassificationScenarioTest`.

Incidente: `e7694f6d-c524-4e1b-93e1-a5bafb5b1702`

## Prima della riclassificazione

Stato incidente: **UNDER_ASSESSMENT** - classificazione corrente: **NIS-ESSENZIALI-2025 / IS-3**

| Adempimento | Stato | Versione | Id versione | Finalizzata | Trasmessa | Classif. nel documento | SHA-256 | Integrità |
|---|---|:-:|---|:-:|:-:|:-:|---|:-:|
| PRE_NOTIFICATION | TRANSMITTED | 1 | `30294490-0019-4b8a-b5ff-b514783baccd` | no | no | IS-3 | `9ac66f70a97498e1…` | ok |
| PRE_NOTIFICATION | TRANSMITTED | 2 | `56a8a590-49e4-4544-a010-b96881cb53f2` | sì | **sì** | IS-3 | `9ac66f70a97498e1…` | ok |
| NOTIFICATION_72H | TRANSMITTED | 1 | `46de72d5-1797-485f-b0d0-b22f85d9c233` | no | no | IS-3 | `e0ce79de47d2490f…` | ok |
| NOTIFICATION_72H | TRANSMITTED | 2 | `5d3decd6-dd95-478a-a281-ca3a39bbd6ec` | sì | **sì** | IS-3 | `e0ce79de47d2490f…` | ok |

## Evento di riclassificazione

| Campo | Valore |
|---|---|
| id | `fe89afab-4a94-4909-ac1b-5323803d27dd` |
| da | NIS-ESSENZIALI-2025 / IS-3 |
| a | NIS-ESSENZIALI-2025 / IS-1 |
| momento | 2026-12-12T15:17:42.032230925Z |
| motivazione | L'analisi forense del 3° giorno ha rilevato l'esfiltrazione di referti clinici verso un server esterno prima della cifratura: l'evento comporta perdita di riservatezza di dati sanitari. |
| dopo notifica 72h | true |
| versione notifica trasmessa | `5d3decd6-dd95-478a-a281-ca3a39bbd6ec` |

## Dopo la riclassificazione

Stato incidente: **UNDER_ASSESSMENT** - classificazione corrente: **NIS-ESSENZIALI-2025 / IS-1**

| Adempimento | Stato | Versione | Id versione | Finalizzata | Trasmessa | Classif. nel documento | SHA-256 | Integrità |
|---|---|:-:|---|:-:|:-:|:-:|---|:-:|
| PRE_NOTIFICATION | TRANSMITTED | 1 | `30294490-0019-4b8a-b5ff-b514783baccd` | no | no | IS-3 | `9ac66f70a97498e1…` | ok |
| PRE_NOTIFICATION | TRANSMITTED | 2 | `56a8a590-49e4-4544-a010-b96881cb53f2` | sì | **sì** | IS-3 | `9ac66f70a97498e1…` | ok |
| NOTIFICATION_72H | TRANSMITTED | 1 | `46de72d5-1797-485f-b0d0-b22f85d9c233` | no | no | IS-3 | `e0ce79de47d2490f…` | ok |
| NOTIFICATION_72H | TRANSMITTED | 2 | `5d3decd6-dd95-478a-a281-ca3a39bbd6ec` | sì | **sì** | IS-3 | `e0ce79de47d2490f…` | ok |

## A chiusura (relazione finale trasmessa)

Stato incidente: **CLOSED** - classificazione corrente: **NIS-ESSENZIALI-2025 / IS-1**

| Adempimento | Stato | Versione | Id versione | Finalizzata | Trasmessa | Classif. nel documento | SHA-256 | Integrità |
|---|---|:-:|---|:-:|:-:|:-:|---|:-:|
| PRE_NOTIFICATION | TRANSMITTED | 1 | `30294490-0019-4b8a-b5ff-b514783baccd` | no | no | IS-3 | `9ac66f70a97498e1…` | ok |
| PRE_NOTIFICATION | TRANSMITTED | 2 | `56a8a590-49e4-4544-a010-b96881cb53f2` | sì | **sì** | IS-3 | `9ac66f70a97498e1…` | ok |
| NOTIFICATION_72H | TRANSMITTED | 1 | `46de72d5-1797-485f-b0d0-b22f85d9c233` | no | no | IS-3 | `e0ce79de47d2490f…` | ok |
| NOTIFICATION_72H | TRANSMITTED | 2 | `5d3decd6-dd95-478a-a281-ca3a39bbd6ec` | sì | **sì** | IS-3 | `e0ce79de47d2490f…` | ok |
| FINAL_REPORT | TRANSMITTED | 1 | `8b67770b-3ded-4f4e-8269-596648945243` | no | no | IS-1 | `81df04aa443d92b2…` | ok |
| FINAL_REPORT | TRANSMITTED | 2 | `3d29cd22-b1ef-4ac0-a017-7c48bb3f9820` | sì | **sì** | IS-1 | `81df04aa443d92b2…` | ok |

