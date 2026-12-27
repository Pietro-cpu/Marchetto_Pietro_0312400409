"use strict";

// =====================================================================
// NIS2 Incident Management - interfaccia web
// Tutta la logica di dominio (soglie, campi obbligatori, termini) è lato
// server: la UI mostra ciò che l'API restituisce e non duplica regole.
// La navigazione è a viste, guidata dall'hash dell'URL:
//   #dashboard  #incidenti  #incidente/{id}/{scheda}  #nuovo
//   #soglie     #tassonomie #matrice
// =====================================================================

const OBLIGATION_LABELS = {
    PRE_NOTIFICATION: "Pre-notifica",
    NOTIFICATION_72H: "Notifica",
    FINAL_REPORT: "Relazione finale"
};

const OBLIGATION_TERMS = {
    PRE_NOTIFICATION: "entro 24 ore",
    NOTIFICATION_72H: "entro 72 ore",
    FINAL_REPORT: "entro 1 mese dalla notifica"
};

const OBLIGATION_ORDER = ["PRE_NOTIFICATION", "NOTIFICATION_72H", "FINAL_REPORT"];

const DOCUMENT_STATUS = {
    DRAFT: ["Bozza", "warn"],
    FINALIZED: ["Finalizzato", "info"],
    TRANSMITTED: ["Trasmesso", "ok"]
};

const INCIDENT_STATUS = {
    OPEN: ["Aperto", ""],
    UNDER_ASSESSMENT: ["Flusso di notifica attivo", "info"],
    CLOSED: ["Chiuso", "ok"]
};

const SERVICE_LABELS = {
    CUP: "CUP - prenotazioni",
    SISTEMI_CLINICI: "Sistemi clinici (CCE)",
    LABORATORIO: "Laboratorio analisi (LIS)"
};

const SERVICE_BASE = {
    CUP: "utenti medi giornalieri del servizio",
    SISTEMI_CLINICI: "operatori sanitari abilitati",
    LABORATORIO: "pazienti con esami in corso in un giorno medio"
};

const SOURCE_LABELS = {
    INCIDENT: "dalla scheda incidente",
    CLASSIFICATION: "dalla classificazione",
    OPERATOR: ""
};

const VIEW_TITLES = {
    dashboard: ["Panoramica", "Stato degli incidenti e scadenze verso il CSIRT Italia"],
    incidenti: ["Incidenti", "Tutti gli incidenti registrati"],
    incidente: ["Dettaglio incidente", "Valutazione, classificazione e adempimenti"],
    nuovo: ["Nuovo incidente", "Registra un evento e valutane la significatività"],
    modifica: ["Modifica incidente", "Correggi o aggiorna i dati: ogni modifica resta nello storico"],
    soglie: ["Soglie di significatività", "Criteri che attivano il flusso di notifica, per servizio critico"],
    tassonomie: ["Tassonomie", "Tassonomia di classificazione e Tassonomia Cyber ACN: fonte, acquisizione, conteggi"],
    matrice: ["Matrice dei campi", "Campi obbligatori e facoltativi per ciascun adempimento"]
};

// Campi di testo brevi (input su una riga); gli altri TEXT usano textarea
const SHORT_TEXT_FIELDS = ["contactName", "contactPhone", "taxonomyId", "taxonomyEntryCode",
    "incidentTitle", "affectedService"];

const state = {
    incidents: [],
    rules: {},
    evaluations: {},       // ultimo esito di valutazione per incidente (dettaglio dei criteri)
    filter: "ALL",
    search: "",
    detail: null,          // { id, tab, sub, docId, violations }
    editing: null          // { id, transmitted } durante la modifica di un incidente
};

let taxonomiesCache = null;
const categoriesCache = {};

// ---------------------------------------------------------------------
// Utilità
// ---------------------------------------------------------------------

/**
 * Errore restituito dall'API: conserva il codice HTTP e il ProblemDetail (RFC 9457) con
 * l'eventuale elenco dei campi non validi.
 */
class ApiError extends Error {
    constructor(status, problem) {
        super(problem?.detail || problem?.title || ("Errore HTTP " + status));
        this.status = status;
        this.problem = problem || {};
    }
}

/**
 * Chiamata all'API REST del backend: invia il corpo in JSON e restituisce la risposta già
 * convertita. Se la risposta è un errore solleva {@link ApiError} con i dettagli del server.
 */
async function api(method, url, body) {

    const options = { method, headers: {} };

    if (body !== undefined) {
        options.headers["Content-Type"] = "application/json";
        options.body = JSON.stringify(body);
    }

    const response = await fetch(url, options);
    const text = await response.text();
    let data = null;

    try {
        data = text ? JSON.parse(text) : null;
    } catch (e) {
        data = { detail: text };
    }

    if (!response.ok) {
        throw new ApiError(response.status, data);
    }

    return data;
}

const $ = id => document.getElementById(id);

/**
 * Rende sicuro un testo da inserire nella pagina (evita l'iniezione di HTML/script, XSS).
 */
function escapeHtml(value) {
    return String(value ?? "").replace(/[&<>"']/g, c => ({
        "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#039;"
    })[c]);
}

/**
 * Data e ora in formato italiano (gg/mm/aa hh:mm); trattino se assente.
 */
function formatDate(value) {
    if (!value) return "—";
    return new Date(value).toLocaleString("it-IT", { dateStyle: "short", timeStyle: "short" });
}

/**
 * Numero con separatore delle migliaia italiano; trattino se assente.
 */
function formatNumber(value) {
    return value === null || value === undefined ? "—" : Number(value).toLocaleString("it-IT");
}

/**
 * Etichetta colorata (badge); kind = ok, warn, bad... per il colore.
 */
function badge(text, kind = "", dot = false) {
    return `<span class="badge ${kind} ${dot ? "dot" : ""}">${escapeHtml(text)}</span>`;
}

/**
 * Nome leggibile del servizio critico (es. CUP, Laboratorio analisi).
 */
function serviceLabel(service) {
    return SERVICE_LABELS[service] || service;
}

/**
 * Messaggio temporaneo in alto nella pagina (conferma o errore).
 */
function toast(html, type = "success") {
    const box = $("toast");
    box.innerHTML = `<div class="${type}">${html}</div>`;
    clearTimeout(toast.timer);
    toast.timer = setTimeout(() => { box.innerHTML = ""; }, type === "error" ? 12000 : 5000);
}

/** Messaggio leggibile da un errore dell'API, con l'elenco delle violazioni. */
function describeError(error) {

    let html = "<strong>" + escapeHtml(error.message) + "</strong>";
    const problem = error.problem || {};

    if (Array.isArray(problem.violations) && problem.violations.length > 0) {
        html += "<ul>" + problem.violations.map(v =>
            `<li>${escapeHtml(v.label)}: ${escapeHtml(v.message)}</li>`).join("") + "</ul>";
    }

    if (problem.errors) {
        html += "<ul>" + Object.entries(problem.errors).map(([k, v]) =>
            `<li>${escapeHtml(k)}: ${escapeHtml(v)}</li>`).join("") + "</ul>";
    }

    return html;
}

/**
 * Scarica l'export di un documento senza lasciare la pagina: in caso di errore
 * mostra il messaggio dell'API invece di aprire la risposta grezza in una scheda.
 */
async function exportDocument(documentId, format) {

    const response = await fetch(`/api/obligation-documents/${documentId}/export?format=${format}`);

    if (!response.ok) {
        let problem = {};
        try { problem = await response.json(); } catch (e) { /* risposta non JSON */ }
        if (response.status === 404 && !problem.detail) {
            problem.detail = "Nessuna versione da esportare: salva prima una bozza del documento.";
        }
        throw new ApiError(response.status, problem);
    }

    const blob = await response.blob();
    const url = URL.createObjectURL(blob);
    const disposition = response.headers.get("Content-Disposition") || "";
    const name = /filename="?([^";]+)"?/.exec(disposition)?.[1] || `documento.${format}`;

    // Il PDF si apre in una nuova scheda; il JSON (o un PDF con popup bloccati) si scarica
    const opened = format === "pdf" ? window.open(url, "_blank") : null;
    if (!opened) {
        const link = document.createElement("a");
        link.href = url;
        link.download = name;
        document.body.appendChild(link);
        link.click();
        link.remove();
    }
    setTimeout(() => URL.revokeObjectURL(url), 60000);
}

/**
 * Mostra un errore in un messaggio temporaneo.
 */
function showError(error) {
    toast(describeError(error), "error");
}

/** Tempo residuo rispetto a un termine: testo e livello (ok, soon, expired). */
function remaining(dueAt) {

    const ms = new Date(dueAt).getTime() - Date.now();
    const abs = Math.abs(ms);
    const days = Math.floor(abs / 86400000);
    const hours = Math.floor((abs % 86400000) / 3600000);
    const minutes = Math.floor((abs % 3600000) / 60000);

    let text = days > 0 ? `${days}g ${hours}h` : hours > 0 ? `${hours}h ${minutes}m` : `${minutes}m`;
    text = ms < 0 ? `scaduto da ${text}` : `mancano ${text}`;

    const level = ms < 0 ? "expired" : ms < 6 * 3600000 ? "soon" : "ok";
    return { text, level };
}

/**
 * Elemento HTML con il conto alla rovescia verso il termine (colorato in base all'urgenza).
 */
function countdown(dueAt) {
    const r = remaining(dueAt);
    return `<span class="countdown ${r.level}" data-due="${escapeHtml(dueAt)}">${r.text}</span>`;
}

// I conti alla rovescia si aggiornano ogni 30 secondi
setInterval(() => {
    document.querySelectorAll("[data-due]").forEach(el => {
        const r = remaining(el.dataset.due);
        el.textContent = r.text;
        el.className = "countdown " + r.level;
    });
}, 30000);

// ---------------------------------------------------------------------
// Navigazione
// ---------------------------------------------------------------------

/**
 * Legge la vista corrente dall'hash dell'URL, es. #incidente/{id}/documents.
 */
function parseHash() {
    const parts = (location.hash.replace(/^#/, "") || "dashboard").split("/");
    return { view: parts[0], id: parts[1], tab: parts[2] };
}

/**
 * Router della SPA: in base all'hash mostra la vista richiesta e ne carica i dati.
 * È richiamato a ogni cambio di hash (link, pulsanti, tasto indietro del browser).
 */
async function route() {

    const { view, id, tab } = parseHash();
    const name = VIEW_TITLES[view] ? view : "dashboard";

    // La modifica riusa il modulo di registrazione
    const section = name === "modifica" ? "nuovo" : name;
    document.querySelectorAll(".view").forEach(v => v.classList.toggle("active", v.id === "view-" + section));
    document.querySelectorAll(".sidebar nav a").forEach(a => {
        const target = a.dataset.view;
        a.classList.toggle("active", target === name
            || ((name === "incidente" || name === "modifica") && target === "incidenti"));
    });

    const [title, subtitle] = VIEW_TITLES[name];
    $("viewTitle").textContent = title;
    $("viewSubtitle").textContent = subtitle;
    window.scrollTo({ top: 0 });

    switch (name) {
        case "dashboard": await loadIncidents(); await renderDashboard(); break;
        case "incidenti": await loadIncidents(); renderIncidentList(); break;
        case "incidente":
            if (!state.detail || state.detail.id !== id) {
                state.detail = { id, tab: tab || "documents" };
            } else if (tab) {
                state.detail.tab = tab;
            }
            await renderDetail();
            break;
        case "nuovo": prepareIncidentForm(); break;
        case "modifica": await prepareEditForm(id); break;
        case "soglie": await loadSignificanceRules(); break;
        case "tassonomie": await loadTaxonomyView(); break;
        case "matrice": await loadMatrix(); break;
    }
}

// Ogni cambio di hash nell'URL (link, pulsanti, avanti/indietro del browser) cambia vista
window.addEventListener("hashchange", route);

/**
 * Apre il dettaglio di un incidente sulla scheda indicata.
 */
function openIncident(id, tab = "documents") {
    state.detail = { id, tab };
    const hash = `#incidente/${id}/${tab}`;
    if (location.hash === hash) {
        renderDetail();
    } else {
        location.hash = hash;
    }
}

// ---------------------------------------------------------------------
// Incidenti: caricamento, panoramica, elenco
// ---------------------------------------------------------------------

/**
 * Carica dall'API l'elenco degli incidenti (usato da panoramica ed elenco).
 */
async function loadIncidents() {

    try {
        state.incidents = await api("GET", "/api/incidents");
    } catch (error) {
        state.incidents = [];
        showError(error);
    }

    state.incidents.sort((a, b) => b.createdAt.localeCompare(a.createdAt));

    const count = status => state.incidents.filter(i => i.status === status).length;
    $("totalIncidents").textContent = state.incidents.length;
    $("openIncidents").textContent = count("OPEN");
    $("assessmentIncidents").textContent = count("UNDER_ASSESSMENT");
    $("closedIncidents").textContent = count("CLOSED");
    $("navIncidentCount").textContent = state.incidents.length || "";
}

/**
 * Badge dell'esito di significatività: significativo, sotto soglia o da valutare.
 */
function significanceBadge(incident) {
    if (incident.significant === true) return badge("Significativo", "bad", true);
    if (incident.significant === false) return badge("Sotto soglia", "ok", true);
    return badge("Da valutare", "", true);
}

/**
 * Badge dello stato dell'incidente.
 */
function statusBadge(status) {
    const [text, kind] = INCIDENT_STATUS[status] || [status, ""];
    return badge(text, kind);
}

/**
 * Tabella HTML degli incidenti, con servizio, stato, esito e data di presa di conoscenza.
 */
function incidentTable(incidents) {

    if (incidents.length === 0) {
        return `<p class="empty">Nessun incidente. <a href="#nuovo">Registra il primo incidente</a>.</p>`;
    }

    return `
        <div class="table-wrap">
        <table>
            <thead><tr><th>Incidente</th><th>Servizio</th><th>Presa di conoscenza</th>
                <th>Significatività</th><th>Stato</th></tr></thead>
            <tbody>
            ${incidents.map(i => `
                <tr class="clickable" data-open="${escapeHtml(i.id)}">
                    <td class="cell-title"><strong>${escapeHtml(i.title)}</strong>
                        <small>${formatNumber(i.outageMinutes)} min · ${formatNumber(i.affectedUsers)} utenti</small></td>
                    <td>${escapeHtml(serviceLabel(i.affectedService))}</td>
                    <td>${formatDate(i.awareAt)}</td>
                    <td>${significanceBadge(i)}</td>
                    <td>${statusBadge(i.status)}</td>
                </tr>`).join("")}
            </tbody>
        </table>
        </div>`;
}

/**
 * Panoramica: incidenti recenti e prossime scadenze degli adempimenti ancora aperti.
 */
async function renderDashboard() {

    $("recentIncidents").innerHTML = incidentTable(state.incidents.slice(0, 5));

    const active = state.incidents.filter(i => i.status === "UNDER_ASSESSMENT");
    const pending = [];

    await Promise.all(active.map(async incident => {
        try {
            const documents = await api("GET", `/api/incidents/${incident.id}/obligation-documents`);
            documents
                .filter(d => d.status !== "TRANSMITTED" && d.dueAt)
                .forEach(d => pending.push({ incident, document: d }));
        } catch (error) {
            // un incidente non leggibile non blocca la panoramica
        }
    }));

    pending.sort((a, b) => a.document.dueAt.localeCompare(b.document.dueAt));

    $("deadlineList").innerHTML = pending.length === 0
        ? `<p class="empty">Nessun adempimento in scadenza.</p>`
        : pending.map(({ incident, document }) => {
            const r = remaining(document.dueAt);
            return `
                <a class="deadline ${r.level === "ok" ? "" : r.level}" href="#incidente/${escapeHtml(incident.id)}/documents">
                    <div>
                        <strong>${OBLIGATION_LABELS[document.obligationType]}</strong>
                        ${badge(DOCUMENT_STATUS[document.status][0], DOCUMENT_STATUS[document.status][1])}
                        <small>${escapeHtml(incident.title)} · termine ${formatDate(document.dueAt)}</small>
                    </div>
                    ${countdown(document.dueAt)}
                </a>`;
        }).join("");
}

/**
 * Elenco completo degli incidenti con filtro per stato e ricerca per titolo.
 */
function renderIncidentList() {

    const search = state.search.toLowerCase();
    const incidents = state.incidents.filter(i =>
        (state.filter === "ALL" || i.status === state.filter)
        && (!search || i.title.toLowerCase().includes(search)));

    $("incidentList").innerHTML = incidentTable(incidents);
}

// Un clic su una riga di tabella con data-open apre il dettaglio di quell'incidente
document.addEventListener("click", event => {
    const row = event.target.closest("[data-open]");
    if (row) openIncident(row.dataset.open);
});

// Filtro dell'elenco per stato dell'incidente
$("statusFilters").addEventListener("click", event => {
    const chip = event.target.closest("[data-filter]");
    if (!chip) return;
    state.filter = chip.dataset.filter;
    document.querySelectorAll("#statusFilters .chip").forEach(c => c.classList.toggle("active", c === chip));
    renderIncidentList();
});

// Ricerca per titolo, aggiornata mentre si digita
$("incidentSearch").addEventListener("input", event => {
    state.search = event.target.value;
    renderIncidentList();
});

// Pulsante "Aggiorna": ricarica l'elenco dal server
$("loadIncidents").addEventListener("click", async () => {
    await loadIncidents();
    renderIncidentList();
});

// ---------------------------------------------------------------------
// Registrazione incidente
// ---------------------------------------------------------------------

/**
 * Converte una data nel formato richiesto dai campi datetime-local (aaaa-mm-ggThh:mm, ora locale).
 */
function toLocalInput(date) {
    const pad = n => String(n).padStart(2, "0");
    return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}T${pad(date.getHours())}:${pad(date.getMinutes())}`;
}

/** Modalità del modulo: null = registrazione, altrimenti l'incidente in modifica. */
function setFormMode(editing) {
    state.editing = editing;
    $("editNotice").hidden = !editing;
    $("changeReasonCard").hidden = !editing;
    $("awareAt").disabled = false;
    $("awareAtHint").textContent = "Da qui decorrono i termini di 24 e 72 ore.";
    $("incidentFormSubmit").textContent = editing ? "Salva modifiche" : "Registra incidente";
    $("incidentFormCancel").setAttribute("href", editing ? `#incidente/${editing.id}/documents` : "#incidenti");
}

/**
 * Carica una sola volta le soglie di significatività, usate per l'anteprima nel modulo.
 */
async function loadRulesOnce() {
    if (Object.keys(state.rules).length === 0) {
        try {
            (await api("GET", "/api/significance-rules")).forEach(r => { state.rules[r.affectedService] = r; });
        } catch (error) {
            // l'anteprima delle soglie è solo informativa
        }
    }
}

/**
 * Prepara il modulo per registrare un nuovo incidente (valori predefiniti, ora corrente).
 */
async function prepareIncidentForm() {

    if (state.editing) {
        $("incidentForm").reset();
        setFormMode(null);
    }
    clearInvalid($("incidentForm"));

    const now = new Date();
    if (!$("detectedAt").value) $("detectedAt").value = toLocalInput(now);
    if (!$("awareAt").value) $("awareAt").value = toLocalInput(now);

    limitToNow();
    await loadRulesOnce();
    updateThresholdPreview();
}

/** Precompila il modulo con i dati dell'incidente. Le regole le applica il server. */
async function prepareEditForm(id) {

    const form = $("incidentForm");
    form.reset();
    clearInvalid(form);

    let incident, documents;
    try {
        [incident, documents] = await Promise.all([
            api("GET", `/api/incidents/${id}`),
            api("GET", `/api/incidents/${id}/obligation-documents`)
        ]);
    } catch (error) {
        showError(error);
        location.hash = "#incidenti";
        return;
    }

    if (incident.status === "CLOSED") {
        toast("L'incidente è chiuso: i dati non sono più modificabili.", "error");
        location.hash = `#incidente/${id}/documents`;
        return;
    }

    const transmitted = documents.filter(d => d.status === "TRANSMITTED");
    setFormMode({ id, transmitted: transmitted.length > 0,
        original: { detectedAt: incident.detectedAt, awareAt: incident.awareAt } });

    $("viewTitle").textContent = "Modifica: " + incident.title;
    $("title").value = incident.title;
    $("description").value = incident.description;
    form.querySelector(`input[name=affectedService][value="${incident.affectedService}"]`).checked = true;
    $("detectedAt").value = toLocalInput(new Date(incident.detectedAt));
    $("awareAt").value = toLocalInput(new Date(incident.awareAt));
    $("outageMinutes").value = incident.outageMinutes;
    $("affectedUsers").value = incident.affectedUsers;
    const bool = v => v === null || v === undefined ? "" : String(v);
    $("confidentialityImpact").value = bool(incident.confidentialityImpact);
    $("integrityImpact").value = bool(incident.integrityImpact);
    $("availabilityImpact").value = bool(incident.availabilityImpact);

    limitToNow();
    const notice = $("editNotice");
    if (transmitted.length > 0) {
        const names = transmitted.map(d => OBLIGATION_LABELS[d.obligationType].toLowerCase()).join(", ");
        notice.className = "alert warn";
        notice.innerHTML = `<strong>Documenti già trasmessi al CSIRT Italia: ${escapeHtml(names)}.</strong>
            I documenti trasmessi restano immutati con i dati del momento della trasmissione; le modifiche
            confluiranno nei prossimi adempimenti. La motivazione è obbligatoria e la presa di conoscenza
            non è più modificabile, perché su di essa sono stati calcolati i termini.`;
        $("awareAt").disabled = true;
        $("awareAtHint").textContent = "Bloccata: è già stato trasmesso almeno un documento.";
        $("changeReasonLabel").textContent = "Motivazione (obbligatoria)";
    } else {
        notice.className = "alert info";
        notice.innerHTML = `Nessun documento è stato ancora trasmesso: puoi correggere liberamente i dati.
            Ogni campo cambiato viene registrato nello storico con il valore precedente.
            Se cambi durata, utenti, servizio o impatti, la significatività andrà rivalutata;
            se cambi la presa di conoscenza, i termini di 24 e 72 ore vengono ricalcolati.`;
        $("changeReasonLabel").textContent = "Motivazione (facoltativa)";
    }

    await loadRulesOnce();
    updateThresholdPreview();
}

/** Mostra, solo a titolo informativo, le soglie del servizio scelto. Decide il server. */
function updateThresholdPreview() {

    const service = document.querySelector("input[name=affectedService]:checked")?.value;
    const rule = state.rules[service];
    const box = $("thresholdPreview");

    if (!rule) {
        box.hidden = true;
        return;
    }

    const users = Number($("affectedUsers").value || 0);
    const percent = rule.servedUsers ? (users * 100 / rule.servedUsers) : 0;

    box.hidden = false;
    box.innerHTML = `
        <strong>Soglie per ${escapeHtml(serviceLabel(service))}:</strong>
        durata ≥ ${rule.outageThresholdMinutes} min <strong>e</strong>
        utenti ≥ ${rule.affectedUsersThresholdPercent}% di ${formatNumber(rule.servedUsers)}
        (${escapeHtml(SERVICE_BASE[service])}) = ${formatNumber(rule.minimumAffectedUsers)} utenti;
        oppure perdita di riservatezza o di integrità confermata.
        <br><span class="hint">Utenti inseriti: ${formatNumber(users)} =
        ${percent.toLocaleString("it-IT", { maximumFractionDigits: 2 })}% del bacino.
        La valutazione la esegue il sistema dopo la registrazione.</span>`;
}

/** Il selettore di data non propone orari futuri: il massimo è l'istante corrente. */
function limitToNow() {
    const now = toLocalInput(new Date());
    ["detectedAt", "awareAt"].forEach(id => $(id).setAttribute("max", now));
}
["detectedAt", "awareAt"].forEach(id => $(id).addEventListener("focus", limitToNow));

// L'anteprima delle soglie si aggiorna quando cambiano servizio o numero di utenti
$("servicePicker").addEventListener("change", updateThresholdPreview);
$("affectedUsers").addEventListener("input", updateThresholdPreview);

/**
 * Il campo data dell'interfaccia ha la precisione del minuto: se in modifica il
 * valore non è stato toccato, si rimanda l'istante originale (con i secondi),
 * così non risulta una modifica che l'utente non ha fatto.
 */
function dateValue(id, editing) {
    const original = editing?.original?.[id];
    if (original && $(id).value === toLocalInput(new Date(original))) {
        return original;
    }
    return new Date($(id).value).toISOString();
}

/**
 * Valore di una scelta Sì/No/Non valutato: true, false oppure null.
 */
function optionalBoolean(id) {
    const value = $(id).value;
    return value === "" ? null : value === "true";
}

/**
 * Evidenzia un campo del modulo come non valido e mostra il messaggio sotto di esso.
 */
function markInvalid(element, message) {
    const field = element.closest(".field");
    field.classList.add("invalid");
    field.insertAdjacentHTML("beforeend", `<span class="field-error">${escapeHtml(message)}</span>`);
}

/**
 * Rimuove tutte le evidenziazioni di errore dal modulo.
 */
function clearInvalid(form) {
    form.querySelectorAll(".field.invalid").forEach(f => f.classList.remove("invalid"));
    form.querySelectorAll(".field-error").forEach(e => e.remove());
}

// Invio del modulo incidente: controlli immediati lato browser (campi obbligatori, ore non
// future, ordine rilevazione/presa di conoscenza), poi POST (registrazione) o PUT (modifica).
// Gli errori restituiti dal server sono mostrati accanto ai campi interessati.
$("incidentForm").addEventListener("submit", async event => {

    event.preventDefault();
    const form = event.target;
    clearInvalid(form);

    // Controllo di compilazione lato client (la validazione vera è lato server)
    let valid = true;
    for (const id of ["title", "description", "detectedAt", "awareAt", "outageMinutes", "affectedUsers"]) {
        if ($(id).value.trim() === "") {
            markInvalid($(id), "Campo obbligatorio");
            valid = false;
        }
    }
    const service = form.querySelector("input[name=affectedService]:checked");
    if (!service) {
        markInvalid($("servicePicker"), "Seleziona il servizio coinvolto");
        valid = false;
    }
    // Rilevamento e presa di conoscenza non possono essere nel futuro (lo verifica anche il server)
    for (const id of ["detectedAt", "awareAt"]) {
        const value = $(id).value;
        if (value && !$(id).disabled && new Date(value) > new Date()) {
            markInvalid($(id), "Non può essere nel futuro");
            valid = false;
        }
    }

    // La presa di conoscenza non può precedere il rilevamento (lo verifica anche il server)
    if ($("detectedAt").value && $("awareAt").value
            && new Date($("awareAt").value) < new Date($("detectedAt").value)) {
        markInvalid($("awareAt"), "Non può precedere il rilevamento");
        markInvalid($("detectedAt"), "Deve precedere la presa di conoscenza");
        valid = false;
    }

    const editing = state.editing;
    if (editing?.transmitted && $("changeReason").value.trim() === "") {
        markInvalid($("changeReason"), "Motivazione obbligatoria: un documento è già stato trasmesso");
        valid = false;
    }
    if (!valid) return;

    const incident = {
        title: $("title").value.trim(),
        description: $("description").value.trim(),
        affectedService: service.value,
        detectedAt: dateValue("detectedAt", editing),
        awareAt: dateValue("awareAt", editing),
        outageMinutes: Number($("outageMinutes").value),
        affectedUsers: Number($("affectedUsers").value),
        confidentialityImpact: optionalBoolean("confidentialityImpact"),
        integrityImpact: optionalBoolean("integrityImpact"),
        availabilityImpact: optionalBoolean("availabilityImpact")
    };

    if (editing) {
        incident.changeReason = $("changeReason").value.trim() || null;
        try {
            const before = await api("GET", `/api/incidents/${editing.id}/changes`);
            const updated = await api("PUT", `/api/incidents/${editing.id}`, incident);
            const after = await api("GET", `/api/incidents/${editing.id}/changes`);
            const count = after.length - before.length;
            delete state.evaluations[editing.id];
            toast(count === 0 ? "Nessun dato cambiato."
                : `Modifica salvata: ${count} ${count === 1 ? "campo aggiornato" : "campi aggiornati"}.`
                  + (updated.significant === null ? " Rivaluta la significatività." : ""),
                count === 0 ? "info" : "success");
            form.reset();
            setFormMode(null);
            openIncident(editing.id, count === 0 ? "documents" : "audit");
        } catch (error) {
            const errors = error.problem?.errors || {};
            Object.entries(errors).forEach(([key, message]) => {
                if ($(key)) markInvalid($(key), message);
            });
            showError(error);
        }
        return;
    }

    try {
        const created = await api("POST", "/api/incidents", incident);
        toast("Incidente registrato. Ora valutane la significatività.");
        form.reset();
        $("thresholdPreview").hidden = true;
        openIncident(created.id);
    } catch (error) {
        const errors = error.problem?.errors || {};
        Object.entries(errors).forEach(([key, message]) => {
            if ($(key)) markInvalid($(key), message);
        });
        showError(error);
    }
});

// ---------------------------------------------------------------------
// Dettaglio incidente
// ---------------------------------------------------------------------

/**
 * Dettaglio dell'incidente: carica incidente, documenti e classificazione, poi disegna
 * intestazione, valutazione di significatività, avanzamento degli adempimenti e scheda attiva.
 */
async function renderDetail() {

    const container = $("incidentDetail");
    const { id } = state.detail;

    let incident, documents, classification = null;

    try {
        [incident, documents] = await Promise.all([
            api("GET", `/api/incidents/${id}`),
            api("GET", `/api/incidents/${id}/obligation-documents`)
        ]);
    } catch (error) {
        container.innerHTML = `<div class="card"><div class="alert error">${describeError(error)}</div>
            <a href="#incidenti" class="btn ghost">← Torna agli incidenti</a></div>`;
        return;
    }

    try {
        classification = await api("GET", `/api/incidents/${id}/classification`);
    } catch (error) {
        if (error.status !== 404) showError(error);
    }

    if (Object.keys(state.rules).length === 0) {
        try {
            (await api("GET", "/api/significance-rules")).forEach(r => { state.rules[r.affectedService] = r; });
        } catch (error) { /* informativo */ }
    }

    $("viewTitle").textContent = incident.title;

    container.innerHTML = `
        <a href="#incidenti" class="back">← Tutti gli incidenti</a>
        ${renderDetailHead(incident, documents, classification)}
        ${renderSignificanceCard(incident, documents)}
        ${documents.length > 0 ? renderStepper(documents) : ""}
        <div class="card" id="detailTabs">
            <div class="tabs">
                ${[["documents", "Adempimenti"], ["classification", "Classificazione"], ["audit", "Traccia e versioni"]]
                    .map(([key, label]) => `<button type="button" data-tab="${key}"
                        class="${state.detail.tab === key ? "active" : ""}">${label}</button>`).join("")}
            </div>
            <div id="tabContent"><p class="empty">Caricamento…</p></div>
        </div>`;

    await renderTab(incident, documents);
}

/**
 * Intestazione del dettaglio: titolo, stato, servizio, dati di impatto e pulsanti principali.
 */
function renderDetailHead(incident, documents, classification) {

    const rule = state.rules[incident.affectedService];
    const percent = rule && rule.servedUsers
        ? ` <span class="hint">(${(incident.affectedUsers * 100 / rule.servedUsers)
            .toLocaleString("it-IT", { maximumFractionDigits: 2 })}%)</span>` : "";

    const rid = [["R", incident.confidentialityImpact, "Riservatezza"],
                 ["I", incident.integrityImpact, "Integrità"],
                 ["D", incident.availabilityImpact, "Disponibilità"]]
        .map(([k, v, title]) => `<span class="${v === true ? "yes" : v === false ? "no" : ""}"
            title="${title}: ${v === null ? "non valutata" : v ? "compromessa" : "non compromessa"}">${k}</span>`).join("");

    const canEvaluate = incident.status !== "CLOSED";
    const canActivate = documents.length === 0;

    return `
        <div class="card">
            <div class="detail-head">
                <div>
                    <h2>${escapeHtml(incident.title)}</h2>
                    <div class="badges">
                        ${statusBadge(incident.status)} ${significanceBadge(incident)}
                        ${classification ? badge(classification.entryCode, "violet") : ""}
                    </div>
                    <p>${escapeHtml(incident.description)}</p>
                </div>
                <div class="detail-actions">
                    ${canEvaluate ? `<a class="btn ghost" href="#modifica/${escapeHtml(incident.id)}">Modifica dati</a>` : ""}
                    ${canEvaluate ? `<button type="button" class="ghost" data-action="evaluate">
                        ${incident.significant === null ? "Valuta significatività" : "Rivaluta"}</button>` : ""}
                    ${canActivate ? `<button type="button" data-action="activate">Attiva flusso di notifica</button>` : ""}
                </div>
            </div>
            <div class="facts">
                <div class="fact"><span>Servizio</span><strong>${escapeHtml(serviceLabel(incident.affectedService))}</strong></div>
                <div class="fact"><span>Rilevamento</span><strong>${formatDate(incident.detectedAt)}</strong></div>
                <div class="fact"><span>Presa di conoscenza</span><strong>${formatDate(incident.awareAt)}</strong></div>
                <div class="fact"><span>Interruzione</span><strong>${formatNumber(incident.outageMinutes)} min</strong></div>
                <div class="fact"><span>Utenti impattati</span><strong>${formatNumber(incident.affectedUsers)}</strong>${percent}</div>
                <div class="fact"><span>Impatto RID</span><span class="rid">${rid}</span></div>
            </div>
        </div>`;
}

/**
 * Riquadro con l'esito della valutazione di significatività e i criteri superati o no.
 */
function renderSignificanceCard(incident, documents) {

    const evaluation = state.evaluations[incident.id];

    if (!evaluation) {
        if (incident.significant === null) {
            return `<div class="card"><div class="verdict unknown">Significatività non ancora valutata.
                Premi "Valuta significatività" per applicare le soglie del servizio.</div></div>`;
        }
        if (documents.length > 0) return "";
        return `<div class="card"><div class="verdict ${incident.significant ? "yes" : "no"}">
            ${incident.significant
                ? "Incidente significativo: puoi attivare il flusso di notifica."
                : "Incidente sotto soglia: il flusso di notifica non si attiva."}
            <span class="hint">Valutato il ${formatDate(incident.significanceEvaluatedAt)}</span></div></div>`;
    }

    const e = evaluation;
    const criterion = (met, title, detail) => `
        <div class="criterion ${met ? "met" : ""}">
            <span class="mark">${met ? "✓" : "–"}</span>
            <div><strong>${title}</strong><small>${detail}</small></div>
        </div>`;

    return `
        <div class="card">
            <div class="card-header"><h2>Valutazione di significatività</h2>
                <span class="hint">${escapeHtml(serviceLabel(e.affectedService))}</span></div>
            <div class="verdict ${e.significant ? "yes" : "no"}">${escapeHtml(e.message)}</div>
            <div class="criteria">
                ${criterion(e.outageThresholdReached, "Durata",
                    `${formatNumber(e.outageMinutes)} min su soglia ${formatNumber(e.outageThresholdMinutes)} min`)}
                <span class="and-sep">E</span>
                ${criterion(e.affectedUsersThresholdReached, "Utenti impattati",
                    `${formatNumber(e.affectedUsers)} = ${e.affectedUsersPercent.toLocaleString("it-IT")}%
                     su soglia ${e.affectedUsersThresholdPercent}% (${formatNumber(e.minimumAffectedUsers)} utenti)`)}
                <span class="and-sep">O</span>
                ${criterion(e.confidentialityBreachTriggered, "Perdita di riservatezza", "criterio indipendente")}
                <span class="and-sep">O</span>
                ${criterion(e.integrityBreachTriggered, "Perdita di integrità", "criterio indipendente")}
            </div>
        </div>`;
}

/**
 * Barra di avanzamento dei tre adempimenti (pre-notifica, notifica, relazione finale) con stato
 * e scadenza di ciascuno.
 */
function renderStepper(documents) {

    const byType = Object.fromEntries(documents.map(d => [d.obligationType, d]));
    const firstOpen = OBLIGATION_ORDER.find(t => byType[t] && byType[t].status !== "TRANSMITTED");

    const steps = OBLIGATION_ORDER.map((type, index) => {
        const d = byType[type];
        if (!d) return "";

        const done = d.status === "TRANSMITTED";
        const current = type === firstOpen;
        const cls = done ? "done" : current && d.overdue ? "late" : current ? "current" : "";

        let meta;
        if (done) {
            meta = `trasmessa il ${formatDate(d.transmittedAt)}${d.transmittedLate ? " " + badge("in ritardo", "bad") : ""}`;
        } else if (d.dueAt) {
            meta = `${countdown(d.dueAt)}<br>termine ${formatDate(d.dueAt)}`;
        } else {
            meta = "il termine decorre dalla trasmissione della notifica";
        }

        return `
            <div class="step ${cls}">
                <div class="step-circle">${done ? "✓" : index + 1}</div>
                <div class="step-title">${OBLIGATION_LABELS[type]}
                    ${badge(DOCUMENT_STATUS[d.status][0], DOCUMENT_STATUS[d.status][1])}</div>
                <div class="step-meta">${OBLIGATION_TERMS[type]}<br>${meta}</div>
            </div>`;
    }).join("");

    return `<div class="card"><div class="stepper">${steps}</div></div>`;
}

/**
 * Disegna la scheda attiva del dettaglio (adempimenti, classificazione, versioni, traccia).
 */
async function renderTab(incident, documents) {

    const content = $("tabContent");
    const detail = state.detail;

    try {
        if (detail.tab === "documents") {
            if (detail.sub === "form") {
                content.innerHTML = await renderDocumentForm(detail.docId, detail.violations, incident, documents);
                await fillEntrySelects(content);
                restoreUnsavedFields(content);
            } else if (detail.sub === "versions") {
                content.innerHTML = await renderVersions(detail.docId);
            } else {
                content.innerHTML = renderDocuments(incident, documents);
            }
        } else if (detail.tab === "classification") {
            content.innerHTML = await renderClassificationPanel(incident.id, incident.status === "CLOSED");
            await fillEntrySelects(content);
            fillCyberEntries(content.querySelector("form[data-form=cyber-add]"));
        } else {
            content.innerHTML = await renderAudit(incident.id);
        }
    } catch (error) {
        content.innerHTML = `<div class="alert error">${describeError(error)}</div>`;
    }
}

// Gestione unica dei clic nel dettaglio incidente (delegazione degli eventi): cambio scheda,
// valutazione, attivazione del flusso, finalizzazione, trasmissione, esportazione...
// Un solo listener serve tutti i pulsanti, anche quelli creati dopo dal JavaScript.
$("incidentDetail").addEventListener("click", async event => {

    const tab = event.target.closest("[data-tab]");
    if (tab) {
        state.detail.sub = null;
        history.replaceState(null, "", `#incidente/${state.detail.id}/${tab.dataset.tab}`);
        state.detail.tab = tab.dataset.tab;
        await renderDetail();
        return;
    }

    const button = event.target.closest("button[data-action]");
    if (!button) return;

    const incidentId = state.detail.id;
    const documentId = button.dataset.document;

    try {
        switch (button.dataset.action) {

            case "evaluate": {
                const result = await api("POST", `/api/incidents/${incidentId}/evaluate-significance`);
                state.evaluations[incidentId] = result;
                toast(escapeHtml(result.message), result.significant ? "success" : "info");
                break;
            }

            case "activate":
                try {
                    await api("POST", `/api/incidents/${incidentId}/obligation-documents`);
                } catch (error) {
                    if (error.problem?.evaluation) {
                        state.evaluations[incidentId] = error.problem.evaluation;
                    }
                    throw error;
                }
                toast("Flusso di notifica attivato: creati i tre adempimenti con i relativi termini.");
                state.detail.tab = "documents";
                state.detail.sub = null;
                break;

            case "open-form":
                Object.assign(state.detail, { sub: "form", docId: documentId, violations: null });
                break;

            case "cyber-remove":
                await api("PUT", `/api/incidents/${incidentId}/cyber-tags`, {
                    entryIds: (state.detail.cyberTags || []).filter(id => id !== button.dataset.entry)
                });
                toast("Attributo rimosso.", "info");
                break;

            case "export":
                await exportDocument(documentId, button.dataset.format);
                return;

            case "open-versions":
                Object.assign(state.detail, { sub: "versions", docId: documentId });
                break;

            case "back-documents":
                state.detail.sub = null;
                break;

            case "transmit":
                if (!confirm("Registrare la trasmissione al CSIRT Italia? Il documento non sarà più modificabile.")) {
                    return;
                }
                await api("POST", `/api/obligation-documents/${documentId}/transmit`);
                toast("Trasmissione registrata.");
                state.detail.sub = null;
                break;

            case "save-and-finalize": {
                const form = button.closest("form");
                await saveDraftFromForm(form);
                try {
                    await api("POST", `/api/obligation-documents/${documentId}/finalize`);
                } catch (error) {
                    state.detail.violations = error.problem?.violations || null;
                    await renderDetail();
                    throw error;
                }
                toast("Documento salvato e finalizzato: il contenuto è congelato in una versione immutabile.");
                state.detail.sub = null;
                break;
            }

            default:
                return;
        }

        await renderDetail();

    } catch (error) {
        showError(error);
        if (button.dataset.action === "activate") await renderDetail();
    }
});

/** Valori scritti nel modulo del documento e non ancora salvati in bozza. */
function captureUnsavedFields() {
    const documentForm = $("tabContent").querySelector("form[data-form=document]");
    if (!documentForm) return;
    state.detail.unsaved = {};
    for (const element of documentForm.elements) {
        if (element.name && !element.readOnly && !element.disabled) {
            state.detail.unsaved[element.name] = element.value;
        }
    }
}

/**
 * Ripristina nel modulo i valori memorizzati da captureUnsavedFields.
 */
function restoreUnsavedFields(container) {
    const values = state.detail.unsaved;
    state.detail.unsaved = null;
    const documentForm = container.querySelector("form[data-form=document]");
    if (!values || !documentForm) return;
    for (const element of documentForm.elements) {
        if (element.name in values && !element.readOnly && !element.disabled) {
            element.value = values[element.name];
        }
    }
}

// Invio dei moduli del dettaglio: il tipo di modulo è indicato da data-form
// (bozza del documento, classificazione, riclassificazione, attributi TC-ACN)
$("incidentDetail").addEventListener("submit", async event => {

    const form = event.target;
    event.preventDefault();
    const incidentId = state.detail.id;

    try {
        switch (form.dataset.form) {

            case "classify":
                captureUnsavedFields();
                await api("POST", `/api/incidents/${incidentId}/classification`, {
                    taxonomyId: form.elements.taxonomyId.value,
                    entryCode: form.elements.entryCode.value
                });
                toast("Classificazione assegnata.");
                break;

            case "reclassify":
                await api("POST", `/api/incidents/${incidentId}/reclassifications`, {
                    taxonomyId: form.elements.taxonomyId.value,
                    entryCode: form.elements.entryCode.value,
                    reason: form.elements.reason.value.trim()
                });
                toast("Riclassificazione registrata. I documenti già trasmessi restano invariati.");
                break;

            case "impact-update": {
                const users = Number(form.elements.impactUsers.value);
                const outage = Number(form.elements.impactOutage.value);
                const reason = form.elements.impactReason.value.trim();
                const current = await api("GET", `/api/incidents/${incidentId}`);
                if (current.affectedUsers === users && current.outageMinutes === outage) {
                    toast("I dati di impatto non sono cambiati.", "info");
                    return;
                }
                captureUnsavedFields();
                const { id, status, significant, significanceEvaluatedAt, createdAt, ...data } = current;
                await api("PUT", `/api/incidents/${incidentId}`, {
                    ...data, affectedUsers: users, outageMinutes: outage, changeReason: reason || null
                });
                // I valori cambiati richiedono una nuova valutazione: la si esegue subito
                const evaluation = await api("POST", `/api/incidents/${incidentId}/evaluate-significance`);
                state.evaluations[incidentId] = evaluation;
                toast(`Dati di impatto aggiornati (${formatNumber(users)} utenti, ${formatNumber(outage)} min).
                    ${escapeHtml(evaluation.message)}`, evaluation.significant ? "success" : "info");
                break;
            }

            case "cyber-add":
                await api("PUT", `/api/incidents/${incidentId}/cyber-tags`, {
                    entryIds: [...(state.detail.cyberTags || []), form.elements.cyberEntry.value]
                });
                toast("Attributo della Tassonomia Cyber ACN aggiunto.");
                break;

            case "document":
                await saveDraftFromForm(form);
                state.detail.violations = null;
                toast("Bozza salvata (nuova versione).");
                break;
        }

        await renderDetail();

    } catch (error) {
        showError(error);
    }
});

// Cambi di selezione: aggiornano gli elenchi dipendenti (voci della tassonomia, valori TC-ACN)
$("incidentDetail").addEventListener("change", async event => {
    if (event.target.name === "taxonomyId") {
        await fillEntrySelect(event.target.form);
    }
    if (event.target.name === "cyberPredicate") {
        fillCyberEntries(event.target.form);
    }
});

// ---------------------------------------------------------------------
// Adempimenti
// ---------------------------------------------------------------------

/**
 * Elenco degli adempimenti dell'incidente con stato, termine e azioni disponibili.
 */
function renderDocuments(incident, documents) {

    if (documents.length === 0) {
        return `<div class="alert info">Il flusso di notifica non è ancora attivo. Valuta la significatività e,
            se l'incidente supera le soglie, premi <strong>Attiva flusso di notifica</strong>.</div>`;
    }

    const items = documents.map(d => {

        const docId = escapeHtml(d.id);
        const [statusText, statusKind] = DOCUMENT_STATUS[d.status];
        const flags = (d.overdue ? badge("Termine scaduto", "bad") : "")
            + (d.transmittedLate ? badge("Trasmesso in ritardo", "bad") : "");
        const due = d.dueAt
            ? `Termine ${formatDate(d.dueAt)}${d.status !== "TRANSMITTED" ? " · " + countdown(d.dueAt) : ""}`
            : "Termine: un mese dalla trasmissione della notifica";

        return `
            <div class="doc">
                <div>
                    <h3>${OBLIGATION_LABELS[d.obligationType]}
                        <span class="hint">${OBLIGATION_TERMS[d.obligationType]}</span>
                        ${badge(statusText, statusKind)} ${flags}</h3>
                    <div class="meta">
                        <span>${due}</span>
                        <span>Trasmesso: ${formatDate(d.transmittedAt)}</span>
                        <span>Versioni: ${d.latestVersionNumber}</span>
                    </div>
                </div>
                <div class="actions">
                    <button type="button" class="small" data-action="open-form" data-document="${docId}">
                        ${d.status === "DRAFT" ? "Compila" : "Visualizza"}</button>
                    ${d.status === "FINALIZED" ? `<button type="button" class="small success"
                        data-action="transmit" data-document="${docId}">Registra trasmissione</button>` : ""}
                    <button type="button" class="small ghost" data-action="open-versions" data-document="${docId}"
                        ${d.latestVersionNumber > 0 ? "" : "disabled"}>Versioni</button>
                    ${["pdf", "json"].map(format => `<button type="button" class="small ghost"
                        data-action="export" data-document="${docId}" data-format="${format}"
                        ${d.latestVersionNumber > 0 ? "" : `disabled title="Salva almeno una bozza per poter esportare il documento"`}>
                        ${format.toUpperCase()}</button>`).join("")}
                </div>
            </div>`;
    }).join("");

    return `
        <div class="doc-list">${items}</div>
        <p class="hint">Ordine di trasmissione obbligato: pre-notifica → notifica → relazione finale.
           L'export riporta la versione trasmessa, altrimenti quella finalizzata o l'ultima bozza.</p>`;
}

/**
 * Campo del modulo guidato in base al tipo previsto dal catalogo (testo, e-mail, sì/no, numero,
 * data, elenco). I campi che arrivano dalla scheda incidente o dalla classificazione sono in
 * sola lettura: si modificano alla fonte.
 */
function renderInput(field, editable) {

    const name = escapeHtml(field.key);
    const value = field.value ?? "";
    const readonly = !editable || field.source !== "OPERATOR";
    const attr = readonly ? "readonly" : "";

    switch (field.type) {
        case "BOOLEAN": {
            const opt = (v, label) => `<option value="${v}" ${String(value) === v ? "selected" : ""}>${label}</option>`;
            return `<select name="${name}" data-type="BOOLEAN" ${readonly ? "disabled" : ""}>
                        ${opt("", "—")}${opt("true", "Sì")}${opt("false", "No")}</select>`;
        }
        case "CHOICE":
            return `<select name="${name}" ${readonly ? "disabled" : ""}>
                <option value="">—</option>
                ${field.allowedValues.map(v => `<option ${v === value ? "selected" : ""}>${escapeHtml(v)}</option>`).join("")}
            </select>`;
        case "EMAIL":
            return `<input type="email" name="${name}" value="${escapeHtml(value)}" ${attr}>`;
        case "INTEGER":
        case "DATETIME":
            return `<input type="text" name="${name}" value="${escapeHtml(field.type === "DATETIME" && value ? formatDate(value) : value)}" readonly>`;
        default:
            return SHORT_TEXT_FIELDS.includes(field.key)
                ? `<input type="text" name="${name}" value="${escapeHtml(value)}" ${attr}>`
                : `<textarea name="${name}" rows="3" ${attr}>${escapeHtml(value)}</textarea>`;
    }
}

/**
 * Dati di impatto aggiornabili in ogni fase: utenti impattati e durata cambiano
 * man mano che si capisce l'estensione dell'incidente. L'aggiornamento modifica la
 * scheda incidente (unica fonte, con storico e motivazione); ogni documento
 * congela il valore del momento in cui viene finalizzato.
 */
async function renderImpactBlock(incident, documents, currentType) {

    const transmitted = documents.filter(d => d.transmittedVersionId);
    const rows = await Promise.all(OBLIGATION_ORDER
        .map(type => transmitted.find(d => d.obligationType === type))
        .filter(Boolean)
        .map(async d => {
            const versions = await api("GET", `/api/obligation-documents/${d.id}/versions`);
            const version = versions.find(v => v.id === d.transmittedVersionId);
            const fields = version ? (JSON.parse(version.content).fields || {}) : {};
            return `<li><strong>${OBLIGATION_LABELS[d.obligationType]}</strong> trasmessa il ${formatDate(d.transmittedAt)}:
                ${formatNumber(fields.affectedUsers)} utenti, ${formatNumber(fields.outageMinutes)} min</li>`;
        }));

    const needsReason = transmitted.length > 0;
    const rule = state.rules[incident.affectedService];
    const minimum = rule ? ` · soglia del servizio: ${formatNumber(rule.minimumAffectedUsers)} utenti
        e ${rule.outageThresholdMinutes} min` : "";

    return `
        <form data-form="impact-update" class="impact-update">
            <div class="impact-head">
                <strong>Dati di impatto</strong>
                <span class="hint">Aggiornali se l'incidente risulta più o meno esteso: il valore confluisce
                    in questo documento (${escapeHtml(OBLIGATION_LABELS[currentType].toLowerCase())}) e nei successivi;
                    i documenti già trasmessi restano invariati${minimum}.</span>
            </div>
            ${rows.length ? `<ul class="impact-history">${rows.join("")}</ul>` : ""}
            <div class="impact-fields">
                <div class="field">
                    <label for="impactUsers">Utenti impattati</label>
                    <input type="number" id="impactUsers" name="impactUsers" min="0" required
                        value="${incident.affectedUsers}">
                </div>
                <div class="field">
                    <label for="impactOutage">Durata dell'interruzione (minuti)</label>
                    <input type="number" id="impactOutage" name="impactOutage" min="0" required
                        value="${incident.outageMinutes}">
                </div>
                <div class="field wide">
                    <label for="impactReason">Motivazione ${needsReason ? "(obbligatoria)" : "(facoltativa)"}</label>
                    <input type="text" id="impactReason" name="impactReason" maxlength="2000"
                        ${needsReason ? "required" : ""}
                        placeholder="Es. l'analisi ha esteso l'infezione ad altri due presidi">
                </div>
                <button type="submit" class="ghost">Aggiorna dati di impatto</button>
            </div>
        </form>`;
}

/**
 * Modulo guidato di un adempimento: campi con obbligatorietà, valori già noti o riusati dagli
 * adempimenti precedenti, errori dell'ultima finalizzazione e pulsanti salva/finalizza/trasmetti/esporta.
 */
async function renderDocumentForm(documentId, violations, incident, documents) {

    const form = await api("GET", `/api/obligation-documents/${documentId}/form`);
    const docId = escapeHtml(form.documentId);

    // Errori per campo: quelli dell'ultimo tentativo di finalizzazione, altrimenti i campi mancanti
    const errors = {};
    (violations || form.missingForFinalization).forEach(v => { errors[v.field] = v.message; });
    const showErrors = Boolean(violations);

    const required = form.fields.filter(f => f.requirement === "REQUIRED").length;
    const missing = form.missingForFinalization.length;
    const done = Math.max(0, required - missing);
    const percent = required ? Math.round(done * 100 / required) : 100;

    const fields = form.fields.map(field => {

        const requirement = field.requirement === "REQUIRED"
            ? `<span class="req req-o" title="obbligatorio">O</span>`
            : `<span class="req req-f" title="facoltativo">F</span>`;
        const reused = field.reusedFrom
            ? badge("riusato da " + OBLIGATION_LABELS[field.reusedFrom], "info") : "";
        const wide = field.type === "TEXT" && !SHORT_TEXT_FIELDS.includes(field.key) ? "wide" : "";
        const error = form.editable && showErrors && errors[field.key]
            ? `<span class="field-error">${escapeHtml(errors[field.key])}</span>` : "";

        return `
            <div class="field ${wide} ${error ? "invalid" : ""}">
                <label class="field-label">${requirement} ${escapeHtml(field.label)} ${reused}
                    <span class="source">${SOURCE_LABELS[field.source]}</span></label>
                ${renderInput(field, form.editable)}
                ${error}
            </div>`;
    }).join("");

    const summary = !form.editable ? ""
        : missing === 0
            ? `<div class="alert ok">Tutti i campi obbligatori sono compilati: il documento può essere finalizzato.</div>`
            : `<div>
                   <span class="hint">Campi obbligatori compilati: <strong>${done} di ${required}</strong></span>
                   <div class="progress"><div style="width:${percent}%"></div></div>
                   ${showErrors ? `<div class="alert error">Finalizzazione rifiutata: correggi i campi evidenziati.</div>`
                       : `<p class="hint">Mancano: ${form.missingForFinalization.map(v => escapeHtml(v.label)).join(", ")}.</p>`}
               </div>`;

    // Tassonomia e codice derivano dalla classificazione dell'incidente: se manca,
    // la si assegna da qui con le tendine (stessa API della scheda Classificazione),
    // così documento e incidente non possono divergere.
    const taxonomyField = form.fields.find(f => f.key === "taxonomyId");
    let classificationBlock = "";
    if (form.editable && taxonomyField) {
        if (!taxonomyField.value) {
            const taxonomies = await loadTaxonomies();
            classificationBlock = `
                <form data-form="classify" class="quick-classify">
                    <div class="quick-classify-head">
                        <strong>Classificazione non ancora assegnata</strong>
                        <span class="hint">Scegli tassonomia e voce: la classificazione viene assegnata
                            all'incidente e i campi del documento si compilano da soli.</span>
                    </div>
                    <div class="quick-classify-fields">
                        ${taxonomyFields(taxonomies)}
                    </div>
                    <button type="submit">Assegna classificazione</button>
                </form>`;
        } else {
            classificationBlock = `
                <p class="hint quick-classify-note">Classificazione: ${badge(taxonomyField.value + " / "
                    + (form.fields.find(f => f.key === "taxonomyEntryCode")?.value || ""), "violet")}
                    Per cambiarla usa <a href="#incidente/${escapeHtml(state.detail.id)}/classification">Riclassifica</a>:
                    la modifica resta tracciata con la motivazione.</p>`;
        }
    }

    const impactBlock = form.editable && incident && incident.status !== "CLOSED"
        ? await renderImpactBlock(incident, documents || [], form.obligationType) : "";

    const buttons = form.editable
        ? `<button type="submit" class="ghost">Salva bozza</button>
           <button type="button" data-action="save-and-finalize" data-document="${docId}">Salva e finalizza</button>`
        : "";

    return `
        <div class="doc-form-head">
            <div>
                <h3>${OBLIGATION_LABELS[form.obligationType]}
                    ${badge(DOCUMENT_STATUS[form.status][0], DOCUMENT_STATUS[form.status][1])}</h3>
                <p class="hint">${form.dueAt ? `Termine ${formatDate(form.dueAt)}` : "Il termine decorre dalla trasmissione della notifica"}
                   · Versione corrente: ${form.latestVersionNumber}.
                   I campi tratteggiati sono riusati automaticamente dalla scheda o dalla classificazione.</p>
            </div>
            <button type="button" class="small ghost" data-action="back-documents">← Adempimenti</button>
        </div>
        ${form.editable ? "" : `<div class="alert info">Documento ${escapeHtml(DOCUMENT_STATUS[form.status][0].toLowerCase())}:
            il contenuto è congelato e non è più modificabile.</div>`}
        ${summary}
        ${classificationBlock}
        ${impactBlock}
        <form data-form="document" data-document="${docId}" novalidate>
            <div class="doc-fields">${fields}</div>
            ${buttons ? `<div class="sticky-actions">${buttons}</div>` : ""}
        </form>`;
}

/**
 * Raccoglie i campi compilati dall'operatore e li salva come nuova versione in bozza.
 */
async function saveDraftFromForm(form) {

    const fields = {};

    for (const element of form.elements) {
        if (!element.name || element.readOnly || element.disabled) continue;

        let value = element.value.trim();
        if (value === "") continue;
        if (element.dataset.type === "BOOLEAN") value = value === "true";

        fields[element.name] = value;
    }

    return api("POST", `/api/obligation-documents/${form.dataset.document}/drafts`, { fields });
}

/**
 * Tabella delle versioni del documento con numero, stato, data e hash SHA-256.
 */
async function renderVersions(documentId) {

    const versions = await api("GET", `/api/obligation-documents/${documentId}/versions`);

    const rows = versions.map(v => `
        <tr>
            <td>${v.versionNumber}</td>
            <td><code>${escapeHtml(v.id)}</code></td>
            <td>${v.finalized ? badge("finalizzata", "info") : badge("bozza")}</td>
            <td>${formatDate(v.createdAt)}</td>
            <td><code title="${escapeHtml(v.contentSha256)}">${escapeHtml(v.contentSha256.substring(0, 16))}…</code></td>
            <td><a href="/api/obligation-document-versions/${escapeHtml(v.id)}/export?format=pdf" target="_blank">PDF</a> ·
                <a href="/api/obligation-document-versions/${escapeHtml(v.id)}/export?format=json" target="_blank">JSON</a></td>
        </tr>`).join("");

    return `
        <div class="doc-form-head">
            <div>
                <h3>Versioni - ${OBLIGATION_LABELS[versions[0]?.obligationType] || ""}</h3>
                <p class="hint">Ogni salvataggio crea una nuova versione immutabile, identificata da id e hash SHA-256.</p>
            </div>
            <button type="button" class="small ghost" data-action="back-documents">← Adempimenti</button>
        </div>
        <div class="table-wrap">
        <table>
            <thead><tr><th>N.</th><th>Id versione</th><th>Tipo</th><th>Creata</th><th>SHA-256</th><th>Export</th></tr></thead>
            <tbody>${rows}</tbody>
        </table>
        </div>`;
}

// ---------------------------------------------------------------------
// Classificazione
// ---------------------------------------------------------------------

/**
 * Elenco delle tassonomie normative (caricato una volta e tenuto in memoria).
 */
async function loadTaxonomies() {
    if (!taxonomiesCache) {
        taxonomiesCache = await api("GET", "/api/normative-taxonomies");
    }
    return taxonomiesCache;
}

/**
 * Categorie e voci di una tassonomia (caricate una volta e tenute in memoria).
 */
async function loadCategories(taxonomyId) {
    if (!categoriesCache[taxonomyId]) {
        categoriesCache[taxonomyId] = await api("GET",
            `/api/normative-taxonomies/${encodeURIComponent(taxonomyId)}/categories`);
    }
    return categoriesCache[taxonomyId];
}

/** Solo le tassonomie ammesse per la classificazione (impostazione lato server). */
function taxonomyFields(taxonomies, selected) {
    const usable = taxonomies.filter(t => t.usableForClassification);
    const single = usable.length === 1;
    return `
        <div class="field">
            <label>Tassonomia</label>
            <select name="taxonomyId" required ${single ? `class="single"` : ""}>
                ${usable.map(t => `<option value="${escapeHtml(t.taxonomyId)}"
                    ${t.taxonomyId === selected ? "selected" : ""}>
                    ${escapeHtml(t.taxonomyId)} - ${escapeHtml(t.title)}</option>`).join("")}
            </select>
        </div>
        <div class="field">
            <label>Voce della tassonomia</label>
            <select name="entryCode" required></select>
        </div>
        <div class="entry-description"></div>`;
}

/**
 * Riempie gli elenchi delle voci in tutti i moduli di classificazione presenti.
 */
async function fillEntrySelects(container) {
    for (const form of container.querySelectorAll("form[data-form=classify], form[data-form=reclassify]")) {
        await fillEntrySelect(form);
    }
}

/**
 * Riempie l'elenco delle voci raggruppate per categoria, con la descrizione breve di ciascuna.
 */
async function fillEntrySelect(form) {

    const categories = await loadCategories(form.elements.taxonomyId.value);
    const select = form.elements.entryCode;

    select.innerHTML = categories.map(category => `
        <optgroup label="${escapeHtml(category.name)}">
            ${category.entries.map(e => `<option value="${escapeHtml(e.entryCode)}"
                data-summary="${escapeHtml(e.summary || "")}"
                data-description="${escapeHtml(e.description)}">${escapeHtml(e.entryCode)}${e.summary
                    ? " · " + escapeHtml(e.summary) : ""}</option>`).join("")}
        </optgroup>`).join("");

    const describe = () => {
        const option = select.selectedOptions[0];
        const box = form.querySelector(".entry-description");
        box.innerHTML = !option ? "" : `
            ${option.dataset.summary ? `<strong>${escapeHtml(option.dataset.summary)}</strong>` : ""}
            <span class="official">Testo ufficiale: ${escapeHtml(option.dataset.description)}</span>`;
    };
    select.onchange = describe;
    describe();
}

// ---------------------------------------------------------------------
// Caratterizzazione facoltativa: Tassonomia Cyber ACN (TC-ACN)
// ---------------------------------------------------------------------

let cyberCatalogCache = null;

/**
 * Catalogo della Tassonomia Cyber ACN (caricato una volta e tenuto in memoria).
 */
async function loadCyberCatalog() {
    if (!cyberCatalogCache) {
        cyberCatalogCache = await api("GET", "/api/taxonomy/catalog");
    }
    return cyberCatalogCache;
}

/**
 * Riquadro degli attributi TC-ACN dell'incidente, con aggiunta e rimozione.
 */
async function renderCyberTags(incidentId, closed) {

    const [catalog, tags] = await Promise.all([
        loadCyberCatalog(),
        api("GET", `/api/incidents/${incidentId}/cyber-tags`)
    ]);
    state.detail.cyberTags = tags.map(t => t.entryId);

    const chips = tags.length === 0
        ? `<p class="hint">Nessun attributo associato.</p>`
        : `<ul class="cyber-tags">${tags.map(t => `
            <li title="${escapeHtml(t.machineTag)}">
                <span class="pred">${escapeHtml(t.predicateLabel)}</span>
                <span>${escapeHtml(t.valueLabel)}</span>
                ${closed ? "" : `<button type="button" class="chip-remove" data-action="cyber-remove"
                    data-entry="${escapeHtml(t.entryId)}" aria-label="Rimuovi">×</button>`}
            </li>`).join("")}</ul>`;

    const form = closed ? "" : `
        <form data-form="cyber-add" class="cyber-add">
            <div class="field">
                <label>Dimensione (predicato)</label>
                <select name="cyberPredicate">
                    ${catalog.predicates.map(p => `<option value="${escapeHtml(p.value)}">
                        ${escapeHtml(p.label)} (${p.entries.length})</option>`).join("")}
                </select>
            </div>
            <div class="field">
                <label>Valore</label>
                <select name="cyberEntry" required></select>
            </div>
            <button type="submit" class="ghost">Aggiungi attributo</button>
            <div class="entry-description cyber-description"></div>
        </form>`;

    return `
        <div class="cyber-section">
            <h4>Caratterizzazione con la Tassonomia Cyber ACN <span class="badge">facoltativa</span></h4>
            <p class="hint">Attributi descrittivi dell'evento (tipo di minaccia, impatto, causa, asset coinvolti…)
               dalla TC-ACN (file JSON in formato MISP, versione del file ${escapeHtml(catalog.sourceVersion ?? "—")}). Non sostituiscono la
               classificazione: compaiono come machinetag nel campo facoltativo di notifica e relazione finale.</p>
            ${chips}
            ${form}
        </div>`;
}

/**
 * Elenco dei valori del predicato TC-ACN scelto, escludendo quelli già assegnati.
 */
function fillCyberEntries(form) {
    const catalog = cyberCatalogCache;
    if (!catalog || !form) return;
    const predicate = catalog.predicates.find(p => p.value === form.elements.cyberPredicate.value);
    const select = form.elements.cyberEntry;
    const taken = new Set(state.detail.cyberTags || []);
    select.innerHTML = (predicate?.entries || []).map(e => `<option value="${escapeHtml(e.id)}"
        ${taken.has(e.id) ? "disabled" : ""}
        data-description="${escapeHtml(e.description || "")}">${escapeHtml(e.label)}</option>`).join("");
    const describe = () => {
        const option = select.selectedOptions[0];
        form.querySelector(".cyber-description").textContent = option?.dataset.description || "";
    };
    select.onchange = describe;
    describe();
}

/**
 * Scheda classificazione: classificazione corrente, modulo di classificazione o riclassificazione
 * (con motivazione) e storico delle riclassificazioni.
 */
async function renderClassificationPanel(incidentId, closed = false) {

    const taxonomies = await loadTaxonomies();

    let current = null;
    try {
        current = await api("GET", `/api/incidents/${incidentId}/classification`);
    } catch (error) {
        if (error.status !== 404) throw error;
    }

    const history = await api("GET", `/api/incidents/${incidentId}/reclassifications`);
    const preferred = current?.taxonomyId;

    const left = !current
        ? `<h4 style="margin-top:0">Assegna la classificazione</h4>
           <p class="hint">La classificazione è vincolata alle voci delle tassonomie caricate: la descrizione
              viene copiata dalla fonte ufficiale.</p>
           <form data-form="classify">
               ${taxonomyFields(taxonomies, preferred)}
               <button type="submit">Assegna classificazione</button>
           </form>`
        : `<div class="classification-box">
               <span class="code">${escapeHtml(current.entryCode)}</span>
               <div>
                   <strong>${escapeHtml(current.taxonomyId)}</strong>
                   <span class="hint">dal ${formatDate(current.classifiedAt)}</span>
                   <p>${escapeHtml(current.description)}</p>
               </div>
           </div>
           ${closed ? `<div class="alert info">Incidente chiuso: la relazione finale è stata trasmessa
              e la classificazione non è più modificabile.</div>` : `
           <h4>Riclassifica</h4>
           <p class="hint">Se la notifica 72h è già stata trasmessa resta invariata: il cambiamento
              viene esposto nella relazione finale.</p>
           <form data-form="reclassify">
               ${taxonomyFields(taxonomies, preferred)}
               <div class="field">
                   <label>Motivazione (almeno 10 caratteri)</label>
                   <textarea name="reason" minlength="10" rows="3" required
                       placeholder="Es. l'analisi forense ha evidenziato l'esfiltrazione di dati sanitari"></textarea>
               </div>
               <button type="submit">Registra riclassificazione</button>
           </form>`}`;

    const timeline = history.length === 0
        ? `<p class="hint">Nessuna riclassificazione.</p>`
        : `<ul class="timeline">${history.map(item => `
            <li>
                <span class="change">${escapeHtml(item.previousEntryCode)} → ${escapeHtml(item.newEntryCode)}</span>
                ${item.afterNotificationTransmitted ? badge("dopo la notifica 72h", "warn") : ""}
                <div class="hint">${formatDate(item.reclassifiedAt)} · ${escapeHtml(item.newTaxonomyId)}</div>
                <em>${escapeHtml(item.reason)}</em>
                <div class="hint">Versione notifica trasmessa: <code>${escapeHtml(item.notificationVersionId || "—")}</code><br>
                Versione relazione finale: <code>${escapeHtml(item.finalReportVersionId || "non ancora finalizzata")}</code></div>
            </li>`).join("")}</ul>`;

    return `
        <div class="two-col">
            <div>${left}</div>
            <div><h4 style="margin-top:0">Storico delle riclassificazioni</h4>${timeline}</div>
        </div>
        ${await renderCyberTags(incidentId, closed)}`;
}

// ---------------------------------------------------------------------
// Traccia
// ---------------------------------------------------------------------

const FIELD_LABELS = {
    title: "Titolo", description: "Descrizione", affectedService: "Servizio",
    detectedAt: "Rilevamento", awareAt: "Presa di conoscenza", outageMinutes: "Interruzione (min)",
    affectedUsers: "Utenti impattati", confidentialityImpact: "Riservatezza",
    integrityImpact: "Integrità", availabilityImpact: "Disponibilità"
};

/**
 * Valore leggibile di un campo nello storico delle modifiche (date, servizio, sì/no).
 */
function changeValue(field, value) {
    if (value === null || value === undefined) return `<span class="hint">non valutato</span>`;
    if (field === "detectedAt" || field === "awareAt") return formatDate(value);
    if (field === "affectedService") return escapeHtml(serviceLabel(value));
    if (value === "true") return "sì";
    if (value === "false") return "no";
    return escapeHtml(value.length > 120 ? value.slice(0, 120) + "…" : value);
}

/**
 * Tabella dello storico delle modifiche all'incidente, dalla più recente.
 */
function renderChanges(changes) {
    if (changes.length === 0) {
        return `<p class="empty">Nessuna modifica ai dati dopo la registrazione.</p>`;
    }
    const rows = changes.slice().reverse().map(c => `
        <tr>
            <td>${formatDate(c.changedAt)}</td>
            <td><strong>${escapeHtml(FIELD_LABELS[c.field] || c.field)}</strong></td>
            <td class="old-value">${changeValue(c.field, c.oldValue)}</td>
            <td>${changeValue(c.field, c.newValue)}</td>
            <td>${c.reason ? escapeHtml(c.reason) : "—"}</td>
            <td>${c.afterTransmission ? badge("dopo la trasmissione", "warn") : badge("prima della trasmissione")}</td>
        </tr>`).join("");
    return `
        <div class="table-wrap">
        <table>
            <thead><tr><th>Quando</th><th>Campo</th><th>Prima</th><th>Dopo</th><th>Motivazione</th><th>Fase</th></tr></thead>
            <tbody>${rows}</tbody>
        </table>
        </div>`;
}

/**
 * Scheda traccia: per ogni documento le versioni con hash e verifica di integrità, gli eventi
 * di riclassificazione e lo storico delle modifiche ai dati dell'incidente.
 */
async function renderAudit(incidentId) {

    const [trail, changes] = await Promise.all([
        api("GET", `/api/incidents/${incidentId}/audit-trail`),
        api("GET", `/api/incidents/${incidentId}/changes`)
    ]);

    const rows = trail.documents.flatMap(d => d.versions.map(v => `
        <tr>
            <td>${OBLIGATION_LABELS[d.obligationType]}</td>
            <td>${v.versionNumber}</td>
            <td><code>${escapeHtml(v.versionId)}</code></td>
            <td>${v.finalized ? badge("finalizzata", "info") : badge("bozza")}
                ${v.versionId === d.transmittedVersionId ? badge("trasmessa", "ok") : ""}</td>
            <td>${v.taxonomyEntryCode ? badge(v.taxonomyEntryCode, "violet") : "—"}</td>
            <td>${formatDate(v.createdAt)}</td>
            <td>${v.integrityVerified ? badge("✓ verificata", "ok") : badge("✗ alterata", "bad")}</td>
        </tr>`)).join("");

    const current = trail.currentClassification;

    return `
        <p>Classificazione corrente:
           ${current ? badge(current.taxonomyId + " / " + current.entryCode, "violet") : "—"}
           · Riclassificazioni: <strong>${trail.reclassifications.length}</strong>
           · <a href="/api/incidents/${escapeHtml(incidentId)}/audit-trail" target="_blank">Traccia completa in JSON</a></p>
        <p class="hint">Per ogni versione: identificativo, classificazione contenuta nel documento e verifica
           dell'hash SHA-256 rispetto al contenuto memorizzato.</p>
        <div class="table-wrap">
        <table>
            <thead><tr><th>Adempimento</th><th>N.</th><th>Id versione</th><th>Stato</th>
                <th>Classif.</th><th>Creata</th><th>Integrità</th></tr></thead>
            <tbody>${rows || "<tr><td colspan='7' class='empty'>Nessun documento.</td></tr>"}</tbody>
        </table>
        </div>
        <h3 class="section-title">Modifiche ai dati dell'incidente</h3>
        <p class="hint">Storico append-only: per ogni campo cambiato, valore precedente, nuovo valore e motivazione.</p>
        ${renderChanges(changes)}`;
}

// ---------------------------------------------------------------------
// Soglie di significatività
// ---------------------------------------------------------------------

const rulesContainer = $("significanceRules");

/**
 * Carica le soglie di significatività e le mostra nella vista dedicata.
 */
async function loadSignificanceRules() {
    try {
        const rules = await api("GET", "/api/significance-rules");
        rules.forEach(r => { state.rules[r.affectedService] = r; });
        renderSignificanceRules(rules);
    } catch (error) {
        rulesContainer.innerHTML = `<div class="alert error">${describeError(error)}</div>`;
    }
}

/**
 * Numero minimo di utenti che corrisponde alla percentuale di soglia (arrotondato per eccesso).
 */
function minimumUsers(served, percent) {
    return Math.ceil(served * percent / 100);
}

/**
 * Vista delle soglie: per ogni servizio critico durata minima, percentuale di utenti e criteri
 * di riservatezza e integrità.
 */
function renderSignificanceRules(rules) {

    if (rules.length === 0) {
        rulesContainer.innerHTML = `<p class="empty">Nessuna regola configurata.</p>`;
        return;
    }

    const order = ["CUP", "SISTEMI_CLINICI", "LABORATORIO"];
    rules.sort((a, b) => order.indexOf(a.affectedService) - order.indexOf(b.affectedService));

    rulesContainer.innerHTML = rules.map(rule => {
        const s = escapeHtml(rule.affectedService);
        const sw = (id, checked, label) => `
            <label class="switch">${label}<input type="checkbox" id="${id}-${s}" ${checked ? "checked" : ""}></label>`;

        return `
            <div class="card rule-card" data-rule="${s}">
                <h3>${escapeHtml(serviceLabel(rule.affectedService))}
                    ${rule.active ? badge("attiva", "ok") : badge("disattivata")}</h3>
                <p class="subtitle">Bacino: ${escapeHtml(SERVICE_BASE[rule.affectedService] || "utenti del servizio")}</p>

                <div class="rule-block">
                    <div class="rule-block-title">Disponibilità - servono entrambe</div>
                    <div class="field">
                        <label for="outage-${s}">Durata minima dell'interruzione</label>
                        <div class="input-suffix"><input type="number" id="outage-${s}" min="1"
                            value="${rule.outageThresholdMinutes}"><span>minuti</span></div>
                    </div>
                    <div class="field">
                        <label for="served-${s}">Bacino di utenti del servizio</label>
                        <div class="input-suffix"><input type="number" id="served-${s}" min="1"
                            value="${rule.servedUsers}"><span>utenti</span></div>
                    </div>
                    <div class="field">
                        <label for="percent-${s}">Utenti impattati, almeno</label>
                        <div class="input-suffix"><input type="number" id="percent-${s}" min="1" max="100"
                            value="${rule.affectedUsersThresholdPercent}"><span>%</span></div>
                        <p class="computed" id="computed-${s}">= almeno ${formatNumber(rule.minimumAffectedUsers)} utenti impattati</p>
                    </div>
                </div>

                <div class="rule-block">
                    <div class="rule-block-title">Criteri indipendenti</div>
                    ${sw("conf", rule.confidentialityBreachSignificant, "Perdita di riservatezza confermata")}
                    ${sw("integ", rule.integrityBreachSignificant, "Perdita di integrità confermata")}
                </div>

                ${sw("active", rule.active, "Regola attiva")}
                <button type="button" data-service="${s}" style="width:100%">Salva regola</button>
            </div>`;
    }).join("");
}

// Mentre si modificano bacino e percentuale, mostra il numero minimo di utenti risultante
rulesContainer.addEventListener("input", event => {
    const card = event.target.closest("[data-rule]");
    if (!card) return;
    const s = card.dataset.rule;
    const served = Number($("served-" + s).value);
    const percent = Number($("percent-" + s).value);
    $("computed-" + s).textContent = served > 0 && percent > 0
        ? `= almeno ${formatNumber(minimumUsers(served, percent))} utenti impattati`
        : "Inserisci bacino e percentuale";
});

// Salvataggio delle soglie di un servizio (PUT /api/significance-rules/{servizio})
rulesContainer.addEventListener("click", async event => {

    const button = event.target.closest("button[data-service]");
    if (!button) return;

    const s = button.dataset.service;
    const request = {
        outageThresholdMinutes: Number($("outage-" + s).value),
        servedUsers: Number($("served-" + s).value),
        affectedUsersThresholdPercent: Number($("percent-" + s).value),
        confidentialityBreachSignificant: $("conf-" + s).checked,
        integrityBreachSignificant: $("integ-" + s).checked,
        active: $("active-" + s).checked
    };

    try {
        await api("PUT", "/api/significance-rules/" + encodeURIComponent(s), request);
        toast("Regola " + escapeHtml(serviceLabel(s)) + " aggiornata.");
        await loadSignificanceRules();
    } catch (error) {
        showError(error);
    }
});

// ---------------------------------------------------------------------
// Tassonomie
// ---------------------------------------------------------------------

/** Scheda della Tassonomia Cyber ACN (guida ACN v2.0, file JSON in formato MISP). */
async function renderCyberTaxonomyCard() {

    const catalog = await loadCyberCatalog();
    const [version] = (await api("GET", "/api/taxonomy/versions"))
        .filter(v => v.id === catalog.versionId);
    const counts = await api("GET", `/api/taxonomy/versions/${catalog.versionId}/counts`);

    const predicates = catalog.predicates.map(p => `
        <li><details>
            <summary><strong>${escapeHtml(p.label)}</strong> <span class="hint">${escapeHtml(p.value)} · ${p.entries.length}</span></summary>
            <ul>${p.entries.map(e => `<li title="${escapeHtml(e.description || "")}">${escapeHtml(e.label)}
                <code>${escapeHtml(e.value)}</code></li>`).join("")}</ul>
        </details></li>`).join("");

    return `
        <div class="card taxonomy-card cyber">
            ${badge("TC-ACN", "violet")} ${badge("caratterizzazione facoltativa", "info")}
            <h3>Tassonomia Cyber dell'ACN</h3>
            <dl>
                <dt>Fonte</dt><dd>Guida operativa ACN, versione 2.0 (novembre 2025), TLP:CLEAR</dd>
                <dt>File dati</dt><dd>JSON in formato MISP (namespace <code>${escapeHtml(catalog.namespace)}</code>,
                    versione del file ${escapeHtml(catalog.sourceVersion ?? "—")})</dd>
                <dt>Acquisita il</dt><dd><strong>${escapeHtml((version?.acquiredAt || "").substring(0, 10) || "—")}</strong></dd>
                <dt>SHA-256 file</dt><dd><code title="${escapeHtml(counts.checksum || "")}">${escapeHtml((counts.checksum || "").substring(0, 16))}…</code></dd>
            </dl>
            <div class="counts">
                <div class="count"><strong>${counts.predicatesCount}</strong><span>predicati</span></div>
                <div class="count"><strong>${counts.entriesCount}</strong><span>valori</span></div>
            </div>
            <details>
                <summary>Mostra predicati e valori</summary>
                <ul class="entries predicates">${predicates}</ul>
            </details>
        </div>`;
}

/**
 * Vista tassonomie: tassonomia di classificazione con categorie e voci, e TC-ACN.
 */
async function loadTaxonomyView() {

    const container = $("taxonomyList");

    try {
        // Solo le tassonomie in uso: quella di classificazione e la TC-ACN (facoltativa)
        const taxonomies = (await loadTaxonomies()).filter(t => t.usableForClassification);

        const cards = await Promise.all(taxonomies.map(async t => {
            const id = encodeURIComponent(t.taxonomyId);
            const [counts, categories] = await Promise.all([
                api("GET", `/api/normative-taxonomies/${id}/counts`),
                loadCategories(t.taxonomyId)
            ]);

            const entries = categories.flatMap(c => c.entries.map(e => `
                <li><strong>${escapeHtml(e.entryCode)}</strong>${e.summary
                    ? `<em>${escapeHtml(e.summary)}</em><br>` : ""}${escapeHtml(e.description)}</li>`)).join("");

            return `
                <div class="card taxonomy-card ${t.usableForClassification ? "usable" : ""}">
                    ${badge(t.taxonomyId, "violet")}
                    ${t.usableForClassification ? badge("usata per la classificazione", "ok")
                        : badge("solo consultazione", "")}
                    <h3>${escapeHtml(t.title)}</h3>
                    <dl>
                        <dt>Atto</dt><dd>${escapeHtml(t.sourceDocument)}</dd>
                        <dt>In vigore dal</dt><dd>${escapeHtml(t.effectiveDate || "—")}</dd>
                        <dt>Acquisita il</dt><dd><strong>${escapeHtml(counts.acquiredAt || "—")}</strong></dd>
                        <dt>SHA-256 file</dt><dd><code title="${escapeHtml(counts.sourceSha256)}">${escapeHtml((counts.sourceSha256 || "").substring(0, 16))}…</code></dd>
                    </dl>
                    <div class="counts">
                        <div class="count"><strong>${counts.categoriesCount}</strong><span>categorie</span></div>
                        <div class="count"><strong>${counts.entriesCount}</strong><span>voci</span></div>
                    </div>
                    <details>
                        <summary>Mostra le voci</summary>
                        <ul class="entries">${entries}</ul>
                    </details>
                </div>`;
        }));

        cards.push(await renderCyberTaxonomyCard());
        container.innerHTML = cards.join("") || `<p class="empty">Nessuna tassonomia caricata.</p>`;
    } catch (error) {
        container.innerHTML = `<div class="alert error">${describeError(error)}</div>`;
    }
}

// ---------------------------------------------------------------------
// Matrice dei campi (generata dal codice)
// ---------------------------------------------------------------------

/**
 * Vista matrice: obbligatorietà di ogni campo nei tre adempimenti, generata dal catalogo del server.
 */
async function loadMatrix() {

    const container = $("fieldMatrix");

    try {
        const rows = await api("GET", "/api/obligation-fields/matrix");
        const cell = r => ({
            REQUIRED: `<span class="req req-o">O</span>`,
            OPTIONAL: `<span class="req req-f">F</span>`,
            NOT_APPLICABLE: `<span class="req req-n">–</span>`
        })[r];

        container.innerHTML = `
            <div class="table-wrap">
            <table class="matrix">
                <thead><tr><th>Campo</th><th>Origine</th><th class="c">Pre-notifica</th>
                    <th class="c">Notifica 72h</th><th class="c">Relazione finale</th></tr></thead>
                <tbody>
                ${rows.map(r => `
                    <tr><td><strong>${escapeHtml(r.label)}</strong><br><code>${escapeHtml(r.field)}</code></td>
                        <td>${badge(r.source)}</td>
                        <td class="c">${cell(r.preNotification)}</td>
                        <td class="c">${cell(r.notification72h)}</td>
                        <td class="c">${cell(r.finalReport)}</td></tr>`).join("")}
                </tbody>
            </table>
            </div>`;
    } catch (error) {
        container.innerHTML = `<div class="alert error">${describeError(error)}</div>`;
    }
}

// ---------------------------------------------------------------------
// Avvio
// ---------------------------------------------------------------------

// Prima visualizzazione: mostra la vista indicata dall'URL (predefinita: panoramica)
route();
