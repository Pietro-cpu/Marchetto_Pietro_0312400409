#!/usr/bin/env bash
# ---------------------------------------------------------------------------
# Scenario simulato end-to-end contro l'applicazione in esecuzione.
# Nessun sistema o dato reale: tutti i dati sono fittizi.
#
#   Ransomware sui sistemi clinici di un'Azienda sanitaria -> classificato ICP-A-1 (infezione)
#   -> pre-notifica e notifica 72h trasmesse -> l'analisi forense rileva
#   esfiltrazione di referti -> riclassificato ICP-A-19 (esfiltrazione) -> relazione finale.
#
# Requisiti: bash, curl, jq (su Windows: Git Bash).
# Uso: ./scripts/scenario-demo.sh [http://localhost:8080]
# ---------------------------------------------------------------------------
set -euo pipefail
BASE="${1:-http://localhost:8080}"
OUT="scenario-output"
mkdir -p "$OUT"

api() { # metodo url [json]
  local method=$1 url=$2 body=${3:-}
  if [[ -n "$body" ]]; then
    curl -sS -f -X "$method" "$BASE$url" -H 'Content-Type: application/json' -d "$body"
  else
    curl -sS -f -X "$method" "$BASE$url"
  fi
}

step() { printf '\n\033[1m== %s\033[0m\n' "$*"; }

AWARE=$(date -u -d '-2 hours' +%Y-%m-%dT%H:%M:%SZ 2>/dev/null || date -u -v-2H +%Y-%m-%dT%H:%M:%SZ)
DETECTED=$(date -u -d '-150 minutes' +%Y-%m-%dT%H:%M:%SZ 2>/dev/null || date -u -v-150M +%Y-%m-%dT%H:%M:%SZ)

step "1. Registrazione incidente (95 min di fermo, 2.400 operatori su 3.000)"
INCIDENT=$(api POST /api/incidents "{
  \"title\": \"Ransomware sui server dei sistemi clinici\",
  \"description\": \"Cifratura dei server della cartella clinica elettronica; reparti in emergenza cartacea.\",
  \"affectedService\": \"SISTEMI_CLINICI\",
  \"detectedAt\": \"$DETECTED\", \"awareAt\": \"$AWARE\",
  \"outageMinutes\": 95, \"affectedUsers\": 2400,
  \"confidentialityImpact\": false, \"integrityImpact\": false, \"availabilityImpact\": true
}" | jq -r .id)
echo "Incidente: $INCIDENT"

step "2. Valutazione di significatività"
api POST "/api/incidents/$INCIDENT/evaluate-significance" | jq '{significant, outageThresholdReached, affectedUsersThresholdReached, availabilityCriterionMet, affectedUsersPercent, message}'

step "3. Classificazione iniziale: DPCM-111-2025-ICP / ICP-A-1"
api POST "/api/incidents/$INCIDENT/classification" '{"taxonomyId":"DPCM-111-2025-ICP","entryCode":"ICP-A-1"}' | jq '{taxonomyId, entryCode}'

step "4. Attivazione del flusso di notifica"
DOCS=$(api POST "/api/incidents/$INCIDENT/obligation-documents")
echo "$DOCS" | jq -r '.[] | "\(.obligationType)\t termine: \(.dueAt)"'
PRE=$(echo "$DOCS" | jq -r '.[] | select(.obligationType=="PRE_NOTIFICATION") | .id')
N72=$(echo "$DOCS" | jq -r '.[] | select(.obligationType=="NOTIFICATION_72H") | .id')
FIN=$(echo "$DOCS" | jq -r '.[] | select(.obligationType=="FINAL_REPORT") | .id')

complete() { # docId fieldsJson
  api POST "/api/obligation-documents/$1/drafts" "{\"fields\": $2}" > /dev/null
  api POST "/api/obligation-documents/$1/finalize" | jq -c '{versionNumber, contentSha256}'
  api POST "/api/obligation-documents/$1/transmit" | jq -c '{obligationType, status, transmittedVersionId, transmittedLate}'
}

COMMON='"contactName":"Responsabile SOC - Mario Rossi","contactEmail":"soc@asl-esempio.it","summary":"Ransomware sui sistemi clinici, servizio interrotto.","suspectedMalicious":true,"crossBorderImpact":false'

step "5. Pre-notifica (24h): bozza, finalizzazione, trasmissione"
complete "$PRE" "{ $COMMON }"

step "6. Notifica (72h)"
complete "$N72" "{ $COMMON, \"severity\":\"ALTA\", \"impactAssessment\":\"Fermo di 95 minuti, 2.400 operatori impattati su 3.000 (80%).\" }"

api GET "/api/incidents/$INCIDENT/audit-trail" > "$OUT/audit-prima.json"

step "7. Riclassificazione tardiva: ICP-A-1 -> ICP-A-19"
api POST "/api/incidents/$INCIDENT/reclassifications" '{
  "taxonomyId":"DPCM-111-2025-ICP","entryCode":"ICP-A-19",
  "reason":"L analisi forense ha rilevato esfiltrazione di referti clinici prima della cifratura."
}' | jq '{previousEntryCode, newEntryCode, reclassifiedAt, afterNotificationTransmitted, notificationVersionId}'

api GET "/api/incidents/$INCIDENT/audit-trail" > "$OUT/audit-dopo.json"

step "8. Relazione finale"
complete "$FIN" "{ $COMMON, \"severity\":\"CRITICA\",
  \"impactAssessment\":\"Fermo di 95 minuti; esfiltrazione di referti.\",
  \"mitigationMeasures\":\"Isolamento rete clinica, ripristino da backup offline, reset credenziali.\",
  \"detailedDescription\":\"Accesso via VPN con credenziali compromesse, movimento laterale, esfiltrazione, cifratura.\",
  \"rootCause\":\"Credenziali VPN compromesse senza MFA.\" }"

step "9. Esportazione documenti (PDF e JSON) in $OUT/"
for d in PRE:$PRE N72:$N72 FIN:$FIN; do
  name=${d%%:*}; id=${d#*:}
  curl -sS -f "$BASE/api/obligation-documents/$id/export?format=pdf"  -o "$OUT/$name.pdf"
  curl -sS -f "$BASE/api/obligation-documents/$id/export?format=json" -o "$OUT/$name.json"
done
ls -1 "$OUT"

step "10. Verifica: la notifica 72h trasmessa è rimasta invariata"
jq -r '.documents[] | select(.obligationType=="NOTIFICATION_72H") | .versions[] | "v\(.versionNumber) \(.versionId) classif=\(.taxonomyEntryCode) sha=\(.contentSha256[0:16]) integrita=\(.integrityVerified)"' "$OUT/audit-prima.json"
jq -r '.documents[] | select(.obligationType=="NOTIFICATION_72H") | .versions[] | "v\(.versionNumber) \(.versionId) classif=\(.taxonomyEntryCode) sha=\(.contentSha256[0:16]) integrita=\(.integrityVerified)"' "$OUT/audit-dopo.json"
echo "Relazione finale - storico classificazione:"
jq '.content.classificationHistory' "$OUT/FIN.json"
