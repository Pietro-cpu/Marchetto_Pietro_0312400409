# Traccia di esecuzione: riclassificazione tardiva

Generata da `LateReclassificationScenarioTest`.

Incidente: `3cb4c067-7212-4d42-9b5f-ffe133b4a4d3`

## Prima della riclassificazione

Stato incidente: **UNDER_ASSESSMENT** - classificazione corrente: **DPCM-111-2025-ICP / ICP-A-1**

| Adempimento | Stato | Versione | Id versione | Finalizzata | Trasmessa | Classif. nel documento | SHA-256 | Integrità |
|---|---|:-:|---|:-:|:-:|:-:|---|:-:|
| PRE_NOTIFICATION | TRANSMITTED | 1 | `f235f3bf-a88a-4528-a82a-fada7b52fbea` | no | no | ICP-A-1 | `7a3c7d21e0d70349…` | ok |
| PRE_NOTIFICATION | TRANSMITTED | 2 | `6cd3f53b-a0bb-4d0f-8f7d-8bfcc1349355` | sì | **sì** | ICP-A-1 | `7a3c7d21e0d70349…` | ok |
| NOTIFICATION_72H | TRANSMITTED | 1 | `8b9c0cb8-84a6-4bae-9544-dec1de263877` | no | no | ICP-A-1 | `e5f7f97bfa3fd6be…` | ok |
| NOTIFICATION_72H | TRANSMITTED | 2 | `75b0e8aa-ea58-48eb-ad6c-dc642c2d5e30` | sì | **sì** | ICP-A-1 | `e5f7f97bfa3fd6be…` | ok |

## Evento di riclassificazione

| Campo | Valore |
|---|---|
| id | `8de23c04-9237-4c1b-9298-2dedf2f3cf75` |
| da | DPCM-111-2025-ICP / ICP-A-1 |
| a | DPCM-111-2025-ICP / ICP-A-19 |
| momento | 2026-12-26T16:21:30.781454038Z |
| motivazione | L'analisi forense del 3° giorno ha rilevato l'esfiltrazione di referti clinici verso un server esterno prima della cifratura: l'evento comporta perdita di riservatezza di dati sanitari. |
| dopo notifica 72h | true |
| versione notifica trasmessa | `75b0e8aa-ea58-48eb-ad6c-dc642c2d5e30` |

## Dopo la riclassificazione

Stato incidente: **UNDER_ASSESSMENT** - classificazione corrente: **DPCM-111-2025-ICP / ICP-A-19**

| Adempimento | Stato | Versione | Id versione | Finalizzata | Trasmessa | Classif. nel documento | SHA-256 | Integrità |
|---|---|:-:|---|:-:|:-:|:-:|---|:-:|
| PRE_NOTIFICATION | TRANSMITTED | 1 | `f235f3bf-a88a-4528-a82a-fada7b52fbea` | no | no | ICP-A-1 | `7a3c7d21e0d70349…` | ok |
| PRE_NOTIFICATION | TRANSMITTED | 2 | `6cd3f53b-a0bb-4d0f-8f7d-8bfcc1349355` | sì | **sì** | ICP-A-1 | `7a3c7d21e0d70349…` | ok |
| NOTIFICATION_72H | TRANSMITTED | 1 | `8b9c0cb8-84a6-4bae-9544-dec1de263877` | no | no | ICP-A-1 | `e5f7f97bfa3fd6be…` | ok |
| NOTIFICATION_72H | TRANSMITTED | 2 | `75b0e8aa-ea58-48eb-ad6c-dc642c2d5e30` | sì | **sì** | ICP-A-1 | `e5f7f97bfa3fd6be…` | ok |

## A chiusura (relazione finale trasmessa)

Stato incidente: **CLOSED** - classificazione corrente: **DPCM-111-2025-ICP / ICP-A-19**

| Adempimento | Stato | Versione | Id versione | Finalizzata | Trasmessa | Classif. nel documento | SHA-256 | Integrità |
|---|---|:-:|---|:-:|:-:|:-:|---|:-:|
| PRE_NOTIFICATION | TRANSMITTED | 1 | `f235f3bf-a88a-4528-a82a-fada7b52fbea` | no | no | ICP-A-1 | `7a3c7d21e0d70349…` | ok |
| PRE_NOTIFICATION | TRANSMITTED | 2 | `6cd3f53b-a0bb-4d0f-8f7d-8bfcc1349355` | sì | **sì** | ICP-A-1 | `7a3c7d21e0d70349…` | ok |
| NOTIFICATION_72H | TRANSMITTED | 1 | `8b9c0cb8-84a6-4bae-9544-dec1de263877` | no | no | ICP-A-1 | `e5f7f97bfa3fd6be…` | ok |
| NOTIFICATION_72H | TRANSMITTED | 2 | `75b0e8aa-ea58-48eb-ad6c-dc642c2d5e30` | sì | **sì** | ICP-A-1 | `e5f7f97bfa3fd6be…` | ok |
| FINAL_REPORT | TRANSMITTED | 1 | `3fedca81-ed80-45e5-b4d0-56972cfe33ce` | no | no | ICP-A-19 | `08d63169cf79e992…` | ok |
| FINAL_REPORT | TRANSMITTED | 2 | `50836e83-f064-42ec-8bfa-d6ab0512876c` | sì | **sì** | ICP-A-19 | `08d63169cf79e992…` | ok |

