"use strict";

// =====================================================================
// NIS2 Incident Management - interfaccia web
// Tutta la logica di dominio (soglie, campi obbligatori, termini) è lato
// server: la UI mostra ciò che l'API restituisce e non duplica regole.
// =====================================================================

const OBLIGATION_LABELS = {
    PRE_NOTIFICATION: "Pre-notifica (24 ore)",
    NOTIFICATION_72H: "Notifica (72 ore)",
    FINAL_REPORT: "Relazione finale (1 mese)"
};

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

const SOURCE_LABELS = {
    INCIDENT: "dalla scheda incidente",
    CLASSIFICATION: "dalla classificazione",
    OPERATOR: ""
};

// Campi di testo brevi (input su una riga); gli altri TEXT usano textarea
const SHORT_TEXT_FIELDS = ["contactName", "contactPhone", "taxonomyId", "taxonomyEntryCode",
    "incidentTitle", "affectedService"];

const incidentList = document.getElementById("incidentList");

// Pannello aperto per ciascun incidente, per ripristinarlo dopo un aggiornamento
const openPanels = {};

let taxonomiesCache = null;
const categoriesCache = {};

// ---------------------------------------------------------------------
// Utilità
// ---------------------------------------------------------------------

class ApiError extends Error {
    constructor(status, problem) {
        super(problem?.detail || problem?.title || ("Errore HTTP " + status));
        this.status = status;
        this.problem = problem || {};
    }
}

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

function escapeHtml(value) {
    return String(value ?? "").replace(/[&<>"']/g, c => ({
        "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#039;"
    })[c]);
}

function formatDate(value) {
    if (!value) {
        return "—";
    }
    return new Date(value).toLocaleString("it-IT", {
        dateStyle: "short", timeStyle: "short"
    });
}

function badge(text, kind = "") {
    return `<span class="badge ${kind}">${escapeHtml(text)}</span>`;
}

function toast(html, type = "success") {
    const box = document.getElementById("toast");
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

    if (problem.evaluation) {
        html += "<br>" + describeEvaluation(problem.evaluation);
    }

    return html;
}

function describeEvaluation(e) {
    const mark = ok => ok ? "raggiunta" : "non raggiunta";
    return `Durata ${e.outageMinutes} min (soglia ${e.outageThresholdMinutes}: ${mark(e.outageThresholdReached)}),
            utenti ${e.affectedUsers} (soglia ${e.affectedUsersThreshold}: ${mark(e.affectedUsersThresholdReached)}),
            perdita di riservatezza: ${e.confidentialityBreachTriggered ? "criterio attivato" : "no"}.`;
}

function showError(error) {
    toast(describeError(error), "error");
}

// ---------------------------------------------------------------------
// Registrazione incidente
// ---------------------------------------------------------------------

function optionalBoolean(id) {
    const value = document.getElementById(id).value;
    return value === "" ? null : value === "true";
}

document.getElementById("incidentForm").addEventListener("submit", async event => {

    event.preventDefault();

    const value = id => document.getElementById(id).value;

    const incident = {
        title: value("title"),
        description: value("description"),
        affectedService: value("affectedService"),
        detectedAt: new Date(value("detectedAt")).toISOString(),
        awareAt: new Date(value("awareAt")).toISOString(),
        outageMinutes: Number(value("outageMinutes")),
        affectedUsers: Number(value("affectedUsers")),
        confidentialityImpact: optionalBoolean("confidentialityImpact"),
        integrityImpact: optionalBoolean("integrityImpact"),
        availabilityImpact: optionalBoolean("availabilityImpact")
    };

    try {
        await api("POST", "/api/incidents", incident);
        toast("Incidente registrato. Valutane la significatività dall'elenco.");
        event.target.reset();
        await loadIncidents();
        document.getElementById("incidenti").scrollIntoView({ behavior: "smooth" });
    } catch (error) {
        showError(error);
    }
});

// ---------------------------------------------------------------------
// Elenco incidenti
// ---------------------------------------------------------------------

document.getElementById("loadIncidents").addEventListener("click", loadIncidents);

async function loadIncidents() {

    let incidents;

    try {
        incidents = await api("GET", "/api/incidents");
    } catch (error) {
        incidentList.textContent = "Errore: " + error.message;
        return;
    }

    const count = status => incidents.filter(i => i.status === status).length;
    document.getElementById("totalIncidents").textContent = incidents.length;
    document.getElementById("openIncidents").textContent = count("OPEN");
    document.getElementById("assessmentIncidents").textContent = count("UNDER_ASSESSMENT");
    document.getElementById("closedIncidents").textContent = count("CLOSED");

    if (incidents.length === 0) {
        incidentList.innerHTML = "<p>Nessun incidente registrato.</p>";
        return;
    }

    incidents.sort((a, b) => b.createdAt.localeCompare(a.createdAt));
    incidentList.innerHTML = incidents.map(renderIncidentCard).join("");

    for (const [incidentId, panel] of Object.entries(openPanels)) {
        if (document.getElementById("panel-" + incidentId)) {
            await openPanel(incidentId, panel.name, panel.arg);
        }
    }
}

function renderIncidentCard(incident) {

    const id = escapeHtml(incident.id);
    const [statusText, statusKind] = INCIDENT_STATUS[incident.status] || [incident.status, ""];

    let significance = badge("Significatività da valutare");
    if (incident.significant === true) significance = badge("Significativo", "bad");
    if (incident.significant === false) significance = badge("Sotto soglia", "ok");

    const impacts = [
        ["R", incident.confidentialityImpact],
        ["I", incident.integrityImpact],
        ["D", incident.availabilityImpact]
    ].map(([k, v]) => `${k}:${v === null ? "?" : v ? "sì" : "no"}`).join(" ");

    return `
        <div class="incident-card">
            <h3>${escapeHtml(incident.title)}</h3>
            <div class="meta">
                ${badge(statusText, statusKind)} ${significance}
                <span><strong>Servizio:</strong> ${escapeHtml(incident.affectedService)}</span>
                <span><strong>Conoscenza:</strong> ${formatDate(incident.awareAt)}</span>
                <span><strong>Durata:</strong> ${escapeHtml(incident.outageMinutes)} min</span>
                <span><strong>Utenti:</strong> ${escapeHtml(incident.affectedUsers)}</span>
                <span><strong>Impatto RID:</strong> ${impacts}</span>
            </div>
            <p>${escapeHtml(incident.description)}</p>
            <div class="actions">
                <button type="button" class="small" data-action="evaluate" data-incident="${id}">
                    Valuta significatività</button>
                <button type="button" class="small" data-action="activate" data-incident="${id}">
                    Attiva flusso di notifica</button>
                <button type="button" class="small secondary" data-action="panel"
                    data-panel="classification" data-incident="${id}">Classificazione</button>
                <button type="button" class="small secondary" data-action="panel"
                    data-panel="documents" data-incident="${id}">Adempimenti</button>
                <button type="button" class="small secondary" data-action="panel"
                    data-panel="audit" data-incident="${id}">Traccia</button>
            </div>
            <div id="panel-${id}"></div>
        </div>`;
}

// ---------------------------------------------------------------------
// Gestione dei pannelli e delle azioni (event delegation)
// ---------------------------------------------------------------------

async function openPanel(incidentId, name, arg) {

    const container = document.getElementById("panel-" + incidentId);
    if (!container) return;

    openPanels[incidentId] = { name, arg };
    container.innerHTML = `<div class="panel">Caricamento...</div>`;

    try {
        switch (name) {
            case "classification":
                container.innerHTML = await renderClassificationPanel(incidentId);
                break;
            case "documents":
                container.innerHTML = await renderDocumentsPanel(incidentId);
                break;
            case "form":
                container.innerHTML = await renderDocumentForm(arg);
                break;
            case "versions":
                container.innerHTML = await renderVersions(incidentId, arg);
                break;
            case "audit":
                container.innerHTML = await renderAudit(incidentId);
                break;
        }
    } catch (error) {
        container.innerHTML = `<div class="panel violations">${describeError(error)}</div>`;
    }

    if (name === "classification") {
        await fillEntrySelects(container);
    }
}

function closePanel(incidentId) {
    delete openPanels[incidentId];
    document.getElementById("panel-" + incidentId).innerHTML = "";
}

incidentList.addEventListener("click", async event => {

    const button = event.target.closest("button[data-action]");
    if (!button) return;

    const incidentId = button.dataset.incident;
    const documentId = button.dataset.document;

    try {
        switch (button.dataset.action) {

            case "evaluate": {
                const result = await api("POST", `/api/incidents/${incidentId}/evaluate-significance`);
                toast(`<strong>${escapeHtml(result.message)}</strong><br>${describeEvaluation(result)}`,
                    result.significant ? "success" : "error");
                await loadIncidents();
                break;
            }

            case "activate":
                await api("POST", `/api/incidents/${incidentId}/obligation-documents`);
                toast("Flusso di notifica attivato: creati i tre adempimenti con i relativi termini.");
                openPanels[incidentId] = { name: "documents" };
                await loadIncidents();
                break;

            case "panel":
                await openPanel(incidentId, button.dataset.panel, documentId);
                break;

            case "close":
                closePanel(incidentId);
                break;

            case "finalize":
                await api("POST", `/api/obligation-documents/${documentId}/finalize`);
                toast("Documento finalizzato: il contenuto è congelato in una nuova versione.");
                await openPanel(incidentId, "documents");
                break;

            case "transmit":
                if (!confirm("Registrare la trasmissione al CSIRT Italia? Il documento non sarà più modificabile.")) {
                    return;
                }
                await api("POST", `/api/obligation-documents/${documentId}/transmit`);
                toast("Trasmissione registrata.");
                await loadIncidents();
                break;

            case "save-and-finalize": {
                const form = button.closest("form");
                await saveDraftFromForm(form);
                await api("POST", `/api/obligation-documents/${documentId}/finalize`);
                toast("Documento salvato e finalizzato.");
                await openPanel(incidentId, "documents");
                break;
            }
        }
    } catch (error) {
        showError(error);
        if (button.dataset.action === "save-and-finalize") {
            await openPanel(incidentId, "form", documentId);
            const panel = document.getElementById("panel-" + incidentId);
            panel.insertAdjacentHTML("afterbegin",
                `<div class="violations">${describeError(error)}</div>`);
        }
    }
});

incidentList.addEventListener("submit", async event => {

    const form = event.target;
    event.preventDefault();

    const incidentId = form.dataset.incident;

    try {
        switch (form.dataset.form) {

            case "classify":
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

            case "document":
                await saveDraftFromForm(form);
                toast("Bozza salvata (nuova versione).");
                await openPanel(incidentId, "form", form.dataset.document);
                return;
        }

        await openPanel(incidentId, "classification");

    } catch (error) {
        showError(error);
    }
});

incidentList.addEventListener("change", async event => {
    if (event.target.name === "taxonomyId") {
        await fillEntrySelect(event.target.form);
    }
});

// ---------------------------------------------------------------------
// Classificazione
// ---------------------------------------------------------------------

async function loadTaxonomies() {
    if (!taxonomiesCache) {
        taxonomiesCache = await api("GET", "/api/normative-taxonomies");
    }
    return taxonomiesCache;
}

async function loadCategories(taxonomyId) {
    if (!categoriesCache[taxonomyId]) {
        categoriesCache[taxonomyId] = await api("GET",
            `/api/normative-taxonomies/${encodeURIComponent(taxonomyId)}/categories`);
    }
    return categoriesCache[taxonomyId];
}

function taxonomyFields(taxonomies) {
    return `
        <label>Tassonomia</label>
        <select name="taxonomyId" required>
            ${taxonomies.map(t => `<option value="${escapeHtml(t.taxonomyId)}">
                ${escapeHtml(t.taxonomyId)} - ${escapeHtml(t.title)}</option>`).join("")}
        </select>
        <label>Voce della tassonomia</label>
        <select name="entryCode" required></select>
        <p class="hint entry-description"></p>`;
}

async function fillEntrySelects(container) {
    for (const form of container.querySelectorAll("form[data-form=classify], form[data-form=reclassify]")) {
        await fillEntrySelect(form);
    }
}

async function fillEntrySelect(form) {

    const categories = await loadCategories(form.elements.taxonomyId.value);
    const select = form.elements.entryCode;

    select.innerHTML = categories.map(category => `
        <optgroup label="${escapeHtml(category.name)}">
            ${category.entries.map(e => `<option value="${escapeHtml(e.entryCode)}"
                data-description="${escapeHtml(e.description)}">${escapeHtml(e.entryCode)}</option>`).join("")}
        </optgroup>`).join("");

    const describe = () => {
        const option = select.selectedOptions[0];
        form.querySelector(".entry-description").textContent = option ? option.dataset.description : "";
    };
    select.onchange = describe;
    describe();
}

async function renderClassificationPanel(incidentId) {

    const taxonomies = await loadTaxonomies();

    let current = null;
    try {
        current = await api("GET", `/api/incidents/${incidentId}/classification`);
    } catch (error) {
        if (error.status !== 404) throw error;
    }

    const history = await api("GET", `/api/incidents/${incidentId}/reclassifications`);
    const id = escapeHtml(incidentId);

    let html = `<div class="panel"><h4>Classificazione secondo la tassonomia</h4>`;

    if (!current) {
        html += `
            <p class="hint">La classificazione è vincolata alle voci delle tassonomie caricate.</p>
            <form data-form="classify" data-incident="${id}">
                ${taxonomyFields(taxonomies)}
                <button type="submit">Assegna classificazione</button>
            </form>`;
    } else {
        html += `
            <p><strong>Attuale:</strong> ${escapeHtml(current.taxonomyId)} /
                <strong>${escapeHtml(current.entryCode)}</strong>
                <span class="hint">(dal ${formatDate(current.classifiedAt)})</span></p>
            <p class="hint">${escapeHtml(current.description)}</p>
            <h4>Riclassificazione</h4>
            <p class="hint">Se la notifica 72h è già stata trasmessa resta invariata: il cambiamento
               verrà esposto nella relazione finale.</p>
            <form data-form="reclassify" data-incident="${id}">
                ${taxonomyFields(taxonomies)}
                <label>Motivazione</label>
                <textarea name="reason" minlength="10" required></textarea>
                <button type="submit">Registra riclassificazione</button>
            </form>`;
    }

    html += `<h4>Storico delle riclassificazioni</h4>`;

    if (history.length === 0) {
        html += "<p class='hint'>Nessuna riclassificazione.</p>";
    }

    history.forEach(item => {
        html += `
            <div class="history-item">
                <strong>${escapeHtml(item.previousEntryCode)} → ${escapeHtml(item.newEntryCode)}</strong>
                (${escapeHtml(item.newTaxonomyId)}) il ${formatDate(item.reclassifiedAt)}
                ${item.afterNotificationTransmitted ? badge("dopo la notifica 72h", "warn") : ""}<br>
                <em>${escapeHtml(item.reason)}</em><br>
                <span class="hint">Versione notifica trasmessa: <code>${escapeHtml(item.notificationVersionId || "—")}</code>,
                versione relazione finale: <code>${escapeHtml(item.finalReportVersionId || "non ancora finalizzata")}</code></span>
            </div>`;
    });

    html += `<button type="button" class="small secondary" data-action="close"
                data-incident="${id}">Chiudi</button></div>`;
    return html;
}

// ---------------------------------------------------------------------
// Adempimenti
// ---------------------------------------------------------------------

async function renderDocumentsPanel(incidentId) {

    const documents = await api("GET", `/api/incidents/${incidentId}/obligation-documents`);
    const id = escapeHtml(incidentId);

    if (documents.length === 0) {
        return `<div class="panel"><p>Flusso di notifica non attivato. Valuta la significatività
                e premi "Attiva flusso di notifica".</p>
                <button type="button" class="small secondary" data-action="close" data-incident="${id}">
                Chiudi</button></div>`;
    }

    const rows = documents.map(d => {

        const docId = escapeHtml(d.id);
        const [statusText, statusKind] = DOCUMENT_STATUS[d.status];
        const due = d.dueAt ? formatDate(d.dueAt) : "dalla trasmissione della notifica";
        const overdue = d.overdue ? badge("Termine scaduto", "bad") : "";
        const late = d.transmittedLate ? badge("Trasmesso in ritardo", "bad") : "";
        const button = (action, label, extra = "", enabled = true, panel = "") =>
            `<button type="button" class="small ${extra}" data-action="${action}" data-incident="${id}"
                data-document="${docId}" ${panel ? `data-panel="${panel}"` : ""}
                ${enabled ? "" : "disabled"}>${label}</button>`;

        return `
            <tr>
                <td><strong>${OBLIGATION_LABELS[d.obligationType]}</strong></td>
                <td>${badge(statusText, statusKind)} ${overdue}${late}</td>
                <td>${due}</td>
                <td>${formatDate(d.transmittedAt)}</td>
                <td>${d.latestVersionNumber}</td>
                <td>
                    ${button("panel", d.status === "DRAFT" ? "Compila" : "Visualizza", "", true, "form")}
                    ${button("transmit", "Registra trasmissione", "", d.status === "FINALIZED")}
                    ${button("panel", "Versioni", "secondary", d.latestVersionNumber > 0, "versions")}
                    <a href="/api/obligation-documents/${docId}/export?format=pdf" target="_blank">PDF</a> ·
                    <a href="/api/obligation-documents/${docId}/export?format=json" target="_blank">JSON</a>
                </td>
            </tr>`;
    }).join("");

    return `
        <div class="panel">
            <h4>Adempimenti verso il CSIRT Italia</h4>
            <table class="docs">
                <tr><th>Adempimento</th><th>Stato</th><th>Termine</th><th>Trasmesso</th>
                    <th>Versioni</th><th>Azioni</th></tr>
                ${rows}
            </table>
            <p class="hint">Ordine di trasmissione obbligato: pre-notifica → notifica → relazione finale.
               L'export PDF/JSON riporta la versione trasmessa, altrimenti quella finalizzata o l'ultima bozza.</p>
            <button type="button" class="small secondary" data-action="close" data-incident="${id}">Chiudi</button>
        </div>`;
}

function renderInput(field, editable) {

    const name = escapeHtml(field.key);
    const value = field.value ?? "";
    const readonly = !editable || field.source !== "OPERATOR";
    const attr = readonly ? "readonly" : "";
    const required = field.requirement === "REQUIRED" && !readonly ? "required" : "";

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
            return `<input type="email" name="${name}" value="${escapeHtml(value)}" ${attr} ${required}>`;
        case "INTEGER":
        case "DATETIME":
            return `<input type="text" name="${name}" value="${escapeHtml(value)}" readonly>`;
        default:
            return SHORT_TEXT_FIELDS.includes(field.key)
                ? `<input type="text" name="${name}" value="${escapeHtml(value)}" ${attr}>`
                : `<textarea name="${name}" ${attr}>${escapeHtml(value)}</textarea>`;
    }
}

async function renderDocumentForm(documentId) {

    const form = await api("GET", `/api/obligation-documents/${documentId}/form`);
    const incidentId = escapeHtml(form.incidentId);
    const docId = escapeHtml(form.documentId);

    const fields = form.fields.map(field => {

        const requirement = field.requirement === "REQUIRED"
            ? badge("obbligatorio", "bad") : badge("facoltativo");
        const reused = field.reusedFrom
            ? badge("riusato da " + OBLIGATION_LABELS[field.reusedFrom], "info") : "";

        return `
            <div class="form-field">
                <label>${escapeHtml(field.label)} ${requirement} ${reused}
                    <span class="source">${SOURCE_LABELS[field.source]}</span></label>
                ${renderInput(field, form.editable)}
            </div>`;
    }).join("");

    const missing = form.missingForFinalization.length === 0
        ? `<p>${badge("Pronto per la finalizzazione", "ok")}</p>`
        : `<div class="violations">Mancano ${form.missingForFinalization.length} campi per finalizzare:
              <ul>${form.missingForFinalization.map(v =>
                  `<li>${escapeHtml(v.label)}: ${escapeHtml(v.message)}</li>`).join("")}</ul></div>`;

    const buttons = form.editable
        ? `<button type="submit">Salva bozza</button>
           <button type="button" data-action="save-and-finalize" data-incident="${incidentId}"
               data-document="${docId}">Salva e finalizza</button>`
        : `<p class="hint">Documento ${escapeHtml(DOCUMENT_STATUS[form.status][0].toLowerCase())}:
              non più modificabile.</p>`;

    return `
        <div class="panel">
            <h4>${OBLIGATION_LABELS[form.obligationType]} ${badge(DOCUMENT_STATUS[form.status][0],
                DOCUMENT_STATUS[form.status][1])}</h4>
            <p class="hint">Termine: ${form.dueAt ? formatDate(form.dueAt) : "decorre dalla trasmissione della notifica"}
               · Versione corrente: ${form.latestVersionNumber}.
               I campi grigi sono riusati automaticamente e non si modificano qui.</p>
            ${form.editable ? missing : ""}
            <form data-form="document" data-incident="${incidentId}" data-document="${docId}">
                ${fields}
                ${buttons}
                <button type="button" class="secondary" data-action="panel" data-panel="documents"
                    data-incident="${incidentId}">Torna agli adempimenti</button>
            </form>
        </div>`;
}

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

async function renderVersions(incidentId, documentId) {

    const versions = await api("GET", `/api/obligation-documents/${documentId}/versions`);
    const id = escapeHtml(incidentId);

    const rows = versions.map(v => `
        <tr>
            <td>${v.versionNumber}</td>
            <td><code>${escapeHtml(v.id)}</code></td>
            <td>${v.finalized ? badge("finalizzata", "info") : "bozza"}</td>
            <td>${formatDate(v.createdAt)}</td>
            <td><code title="${escapeHtml(v.contentSha256)}">${escapeHtml(v.contentSha256.substring(0, 16))}…</code></td>
            <td><a href="/api/obligation-document-versions/${escapeHtml(v.id)}/export?format=pdf" target="_blank">PDF</a> ·
                <a href="/api/obligation-document-versions/${escapeHtml(v.id)}/export?format=json" target="_blank">JSON</a></td>
        </tr>`).join("");

    return `
        <div class="panel">
            <h4>Versioni (immutabili) - ${OBLIGATION_LABELS[versions[0]?.obligationType] || ""}</h4>
            <table class="versions">
                <tr><th>N.</th><th>Id versione</th><th>Tipo</th><th>Creata</th><th>SHA-256</th><th>Export</th></tr>
                ${rows}
            </table>
            <button type="button" class="small secondary" data-action="panel" data-panel="documents"
                data-incident="${id}">Torna agli adempimenti</button>
        </div>`;
}

async function renderAudit(incidentId) {

    const trail = await api("GET", `/api/incidents/${incidentId}/audit-trail`);
    const id = escapeHtml(incidentId);

    const rows = trail.documents.flatMap(d => d.versions.map(v => `
        <tr>
            <td>${OBLIGATION_LABELS[d.obligationType]}</td>
            <td>${DOCUMENT_STATUS[d.status][0]}</td>
            <td>${v.versionNumber}</td>
            <td><code>${escapeHtml(v.versionId)}</code></td>
            <td>${v.finalized ? "sì" : "no"}</td>
            <td>${v.versionId === d.transmittedVersionId ? badge("trasmessa", "ok") : ""}</td>
            <td>${escapeHtml(v.taxonomyEntryCode || "—")}</td>
            <td>${v.integrityVerified ? badge("ok", "ok") : badge("KO", "bad")}</td>
        </tr>`)).join("");

    const current = trail.currentClassification;

    return `
        <div class="panel">
            <h4>Traccia dell'incidente</h4>
            <p>Stato: ${badge(INCIDENT_STATUS[trail.status][0], INCIDENT_STATUS[trail.status][1])}
               · Classificazione corrente:
               <strong>${current ? escapeHtml(current.taxonomyId + " / " + current.entryCode) : "—"}</strong>
               · Riclassificazioni: ${trail.reclassifications.length}</p>
            <table class="versions">
                <tr><th>Adempimento</th><th>Stato</th><th>N.</th><th>Id versione</th><th>Finalizzata</th>
                    <th>Trasmessa</th><th>Classif.</th><th>Integrità</th></tr>
                ${rows || "<tr><td colspan='8'>Nessun documento.</td></tr>"}
            </table>
            <p class="hint"><a href="/api/incidents/${id}/audit-trail" target="_blank">Traccia completa in JSON</a></p>
            <button type="button" class="small secondary" data-action="close" data-incident="${id}">Chiudi</button>
        </div>`;
}

// ---------------------------------------------------------------------
// Regole di significatività
// ---------------------------------------------------------------------

const rulesContainer = document.getElementById("significanceRules");

async function loadSignificanceRules() {
    try {
        renderSignificanceRules(await api("GET", "/api/significance-rules"));
    } catch (error) {
        rulesContainer.textContent = "Errore nel caricamento delle regole: " + error.message;
    }
}

function renderSignificanceRules(rules) {

    if (rules.length === 0) {
        rulesContainer.textContent = "Nessuna regola configurata.";
        return;
    }

    rulesContainer.innerHTML = rules.map(rule => {
        const s = escapeHtml(rule.affectedService);
        return `
            <div class="stat-card">
                <h3>${s}</h3>
                <label for="outage-${s}">Soglia durata (minuti)</label>
                <input type="number" id="outage-${s}" min="1" value="${rule.outageThresholdMinutes}">
                <label for="users-${s}">Soglia utenti impattati</label>
                <input type="number" id="users-${s}" min="1" value="${rule.affectedUsersThreshold}">
                <label><input type="checkbox" id="conf-${s}" ${rule.confidentialityBreachSignificant ? "checked" : ""}
                    style="width:auto"> Perdita di riservatezza sempre significativa</label>
                <label><input type="checkbox" id="active-${s}" ${rule.active ? "checked" : ""}
                    style="width:auto"> Regola attiva</label>
                <button type="button" data-service="${s}">Salva</button>
            </div>`;
    }).join("");
}

rulesContainer.addEventListener("click", async event => {

    const button = event.target.closest("button[data-service]");
    if (!button) return;

    const s = button.dataset.service;
    const request = {
        outageThresholdMinutes: Number(document.getElementById("outage-" + s).value),
        affectedUsersThreshold: Number(document.getElementById("users-" + s).value),
        confidentialityBreachSignificant: document.getElementById("conf-" + s).checked,
        active: document.getElementById("active-" + s).checked
    };

    try {
        await api("PUT", "/api/significance-rules/" + encodeURIComponent(s), request);
        toast("Regola " + escapeHtml(s) + " aggiornata.");
        await loadSignificanceRules();
    } catch (error) {
        showError(error);
    }
});

// ---------------------------------------------------------------------
// Matrice dei campi (generata dal codice)
// ---------------------------------------------------------------------

async function loadMatrix() {

    const container = document.getElementById("fieldMatrix");

    try {
        const rows = await api("GET", "/api/obligation-fields/matrix");
        const symbol = r => ({ REQUIRED: "O", OPTIONAL: "F", NOT_APPLICABLE: "-" })[r];

        container.innerHTML = `
            <table class="matrix">
                <tr><th>Campo</th><th>Origine</th><th class="c">Pre-notifica</th>
                    <th class="c">Notifica 72h</th><th class="c">Relazione finale</th></tr>
                ${rows.map(r => `
                    <tr><td>${escapeHtml(r.label)}<br><code>${escapeHtml(r.field)}</code></td>
                        <td>${escapeHtml(r.source)}</td>
                        <td class="c">${symbol(r.preNotification)}</td>
                        <td class="c">${symbol(r.notification72h)}</td>
                        <td class="c">${symbol(r.finalReport)}</td></tr>`).join("")}
            </table>`;
    } catch (error) {
        container.textContent = "Errore: " + error.message;
    }
}

// ---------------------------------------------------------------------
// Avvio
// ---------------------------------------------------------------------

loadIncidents();
loadSignificanceRules();
loadMatrix();
