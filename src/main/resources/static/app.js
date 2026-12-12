
// ELEMENTI HTML
const incidentForm = document.getElementById("incidentForm");
const message = document.getElementById("message");
const incidentList = document.getElementById("incidentList");
const loadIncidentsButton = document.getElementById("loadIncidents");
const significanceRulesContainer = document.getElementById("significanceRules");

// REGISTRAZIONE NUOVO INCIDENTE
incidentForm.addEventListener("submit", async function(event) {

    event.preventDefault();

    const incident = {
        title: document.getElementById("title").value,
        description: document.getElementById("description").value,
        affectedService: document.getElementById("affectedService").value,

        affectedUsers: Number(
            document.getElementById("affectedUsers").value
        ),

        detectedAt: new Date(
            document.getElementById("detectedAt").value
        ).toISOString(),

        awareAt: new Date(
            document.getElementById("awareAt").value
        ).toISOString(),

        outageMinutes: Number(
            document.getElementById("outageMinutes").value
        ),

        confidentialityImpact: convertBoolean("confidentialityImpact"),
        integrityImpact: convertBoolean("integrityImpact"),
        availabilityImpact: convertBoolean("availabilityImpact")
    };

    try {
        const response = await fetch("/api/incidents", {
            method: "POST",
            headers: {
                "Content-Type": "application/json"
            },
            body: JSON.stringify(incident)
        });

        if (!response.ok) {
            const errorText = await response.text();
            throw new Error(errorText || "Errore durante il salvataggio");
        }

        showMessage("Incidente registrato correttamente!", "green");

        incidentForm.reset();

        await loadIncidents();

    } catch (error) {
        showMessage("Errore: " + error.message, "red");
    }
});

// CONVERSIONE DEI VALORI BOOLEANI
function convertBoolean(id) {

    const value = document.getElementById(id).value;

    if (value === "") {
        return null;
    }

    return value === "true";
}

// MESSAGGI ALL'UTENTE
function showMessage(text, color) {
    message.textContent = text;
    message.style.color = color;
}

// CARICAMENTO INCIDENTI
loadIncidentsButton.addEventListener("click", loadIncidents);

async function loadIncidents() {

    try {
        const response = await fetch("/api/incidents");

        if (!response.ok) {
            throw new Error("Impossibile recuperare gli incidenti");
        }

        const incidents = await response.json();

        document.getElementById("totalIncidents").textContent =
            incidents.length;

        document.getElementById("openIncidents").textContent =
            incidents.filter(i => i.status === "OPEN").length;

        document.getElementById("assessmentIncidents").textContent =
            incidents.filter(i => i.status === "UNDER_ASSESSMENT").length;

        document.getElementById("closedIncidents").textContent =
            incidents.filter(i => i.status === "CLOSED").length;

        if (incidents.length === 0) {
            incidentList.innerHTML = "<p>Nessun incidente registrato.</p>";
            return;
        }

        incidentList.innerHTML = "";

		incidents.forEach(incident => {

		const card = document.createElement("div");
		card.className = "incident-card";

		card.innerHTML = `
		    <h3>${escapeHtml(incident.title)}</h3>

		    <p><strong>ID:</strong> ${escapeHtml(incident.id)}</p>

		    <p><strong>Servizio:</strong>
		        ${escapeHtml(incident.affectedService)}</p>

		    <p><strong>Descrizione:</strong>
		        ${escapeHtml(incident.description)}</p>

		    <p><strong>Stato:</strong>
		        ${escapeHtml(incident.status)}</p>

		    <button type="button"
				console.log("ID INCIDENTE:", incident.id, incident);
		        data-classification-incident="${escapeHtml(incident.id)}">
		        Gestisci classificazione
		    </button>

		    <div id="classification-${escapeHtml(incident.id)}"
		         class="classification-panel">
		    </div>

		    <hr>
		`;

		incidentList.appendChild(card);
        });

    } catch (error) {
        incidentList.textContent = "Errore: " + error.message;
    }
}

// PROTEZIONE CONTENUTI HTML
function escapeHtml(value) {

    return String(value ?? "").replace(/[&<>"']/g, character => ({
        "&": "&amp;",
        "<": "&lt;",
        ">": "&gt;",
        '"': "&quot;",
        "'": "&#039;"
    })[character]);
}

// CARICAMENTO REGOLE DI SIGNIFICATIVITA'
async function loadSignificanceRules() {

    try {
        const response = await fetch("/api/significance-rules");

        if (!response.ok) {
            throw new Error("Impossibile recuperare le regole");
        }

        const rules = await response.json();

        renderSignificanceRules(rules);

    } catch (error) {
        significanceRulesContainer.textContent =
            "Errore nel caricamento delle regole: " + error.message;
    }

	
	
	
	
}





// VISUALIZZAZIONE REGOLE
function renderSignificanceRules(rules) {

    significanceRulesContainer.innerHTML = "";

    if (rules.length === 0) {
        significanceRulesContainer.textContent =
            "Nessuna regola configurata.";
        return;
    }

    rules.forEach(rule => {

        const service = escapeHtml(rule.affectedService);

        const card = document.createElement("div");
        card.className = "stat-card";

        card.innerHTML = `
            <h3>${service}</h3>

            <div class="form-group">
                <label for="outage-${service}">
                    Soglia durata (minuti)
                </label>

                <input
                    type="number"
                    id="outage-${service}"
                    min="0"
                    value="${rule.outageThresholdMinutes}"
                    required
                >
            </div>

            <div class="form-group">
                <label for="users-${service}">
                    Soglia utenti coinvolti
                </label>

                <input
                    type="number"
                    id="users-${service}"
                    min="0"
                    value="${rule.affectedUsersThreshold}"
                    required
                >
            </div>

            <div class="form-group">
                <label for="active-${service}">
                    Regola attiva
                </label>

                <input
                    type="checkbox"
                    id="active-${service}"
                    ${rule.active ? "checked" : ""}
                >
            </div>

            <button type="button" data-service="${service}">
                Salva modifiche
            </button>
        `;

        significanceRulesContainer.appendChild(card);
    });
}

// SALVATAGGIO MODIFICHE ALLE REGOLE
significanceRulesContainer.addEventListener("click", async function(event) {

    const button = event.target.closest("button[data-service]");

    if (!button) {
        return;
    }

    const service = button.dataset.service;

    const outageThreshold = Number(
        document.getElementById("outage-" + service).value
    );

    const usersThreshold = Number(
        document.getElementById("users-" + service).value
    );

    const active = document.getElementById(
        "active-" + service
    ).checked;

    if (
        !Number.isInteger(outageThreshold) ||
        !Number.isInteger(usersThreshold) ||
        outageThreshold < 0 ||
        usersThreshold < 0
    ) {
        showMessage(
            "Inserisci soglie intere e non negative.",
            "red"
        );
        return;
    }

    const request = {
        outageThresholdMinutes: outageThreshold,
        affectedUsersThreshold: usersThreshold,
        active: active
    };

    try {
        const response = await fetch(
            "/api/significance-rules/" + encodeURIComponent(service),
            {
                method: "PUT",
                headers: {
                    "Content-Type": "application/json"
                },
                body: JSON.stringify(request)
            }
        );

        if (!response.ok) {
            throw new Error("Impossibile aggiornare la regola");
        }

        showMessage(
            "Regola " + service + " aggiornata correttamente!",
            "green"
        );

        await loadSignificanceRules();

    } catch (error) {
        showMessage("Errore: " + error.message, "red");
    }
	
	
	// APERTURA PANNELLO CLASSIFICAZIONE

	incidentList.addEventListener("click", async function(event) {

	    const button = event.target.closest(
	        "button[data-classification-incident]"
	    );

	    if (!button) {
	        return;
	    }

	    alert("Pulsante cliccato!");

	    const incidentId = button.dataset.classificationIncident;

	    alert("ID incidente: " + incidentId);

	    await loadClassificationPanel(incidentId);

	});


	// CARICAMENTO CLASSIFICAZIONE E STORICO

	async function loadClassificationPanel(incidentId) {

	    const panel = document.getElementById(
	        "classification-" + incidentId
	    );

	    panel.innerHTML = "<p>Caricamento classificazione...</p>";

	    try {

	        const classificationResponse = await fetch(
	            "/api/incidents/" + encodeURIComponent(incidentId)
	            + "/classification"
	        );

	        let classification = null;

	        if (classificationResponse.status === 404) {

	            classification = null;

	        } else if (!classificationResponse.ok) {

	            throw new Error(
	                "Impossibile recuperare la classificazione"
	            );

	        } else {

	            classification = await classificationResponse.json();

	        }

	        const historyResponse = await fetch(
	            "/api/incidents/" + encodeURIComponent(incidentId)
	            + "/reclassifications"
	        );

	        if (!historyResponse.ok) {

	            throw new Error("Impossibile recuperare lo storico");

	        }

	        const history = await historyResponse.json();

	        renderClassificationPanel(
	            incidentId,
	            classification,
	            history
	        );

	    } catch (error) {

	        panel.textContent = "Errore: " + error.message;

	    }

	}


	// VISUALIZZAZIONE DEL PANNELLO

	function renderClassificationPanel(
	    incidentId,
	    classification,
	    history
	) {

	    const panel = document.getElementById(
	        "classification-" + incidentId
	    );

	    let html = "";

	    html += "<h3>Gestione classificazione</h3>";

	    if (classification === null) {

	        html += `
	            <h4>Assegnazione iniziale</h4>

	            <form data-initial-classification="${escapeHtml(incidentId)}">

	                <label>Tassonomia</label>
	                <input name="taxonomyId"
	                    type="text"
	                    placeholder="Es. NIS-IMPORTANTI-2025"
	                    required>

	                <label>Codice classificazione</label>
	                <input name="entryCode"
	                    type="text"
	                    placeholder="Es. IS-1"
	                    required>

	                <label>Descrizione</label>
	                <textarea name="description"
	                    required></textarea>

	                <button type="submit">
	                    Assegna classificazione
	                </button>

	            </form>
	        `;

	    } else {

	        html += `
	            <h4>Classificazione attuale</h4>

	            <p><strong>Tassonomia:</strong>
	                ${escapeHtml(classification.taxonomyId)}</p>

	            <p><strong>Codice:</strong>
	                ${escapeHtml(classification.entryCode)}</p>

	            <p><strong>Descrizione:</strong>
	                ${escapeHtml(classification.description)}</p>

	            <h4>Registra riclassificazione</h4>

	            <form data-reclassification="${escapeHtml(incidentId)}">

	                <label>Nuova tassonomia</label>
	                <input name="taxonomyId"
	                    type="text"
	                    required>

	                <label>Nuovo codice</label>
	                <input name="entryCode"
	                    type="text"
	                    required>

	                <label>Descrizione</label>
	                <textarea name="description"
	                    required></textarea>

	                <label>Motivazione della riclassificazione</label>
	                <textarea name="reason"
	                    required></textarea>

	                <button type="submit">
	                    Registra riclassificazione
	                </button>

	            </form>
	        `;

	    }

	    html += "<h4>Storico riclassificazioni</h4>";

	    if (!Array.isArray(history) || history.length === 0) {

	        html += "<p>Nessuna riclassificazione registrata.</p>";

	    } else {

	        history.forEach(item => {

	            html += `
	                <div class="history-item">

	                    <p><strong>Da:</strong>
	                        ${escapeHtml(item.previousTaxonomyId)}
	                        / ${escapeHtml(item.previousEntryCode)}</p>

	                    <p><strong>A:</strong>
	                        ${escapeHtml(item.newTaxonomyId)}
	                        / ${escapeHtml(item.newEntryCode)}</p>

	                    <p><strong>Motivazione:</strong>
	                        ${escapeHtml(item.reason)}</p>

	                    <p><strong>Data:</strong>
	                        ${escapeHtml(item.reclassifiedAt)}</p>

	                    <p><strong>Versione notifica 72h:</strong>
	                        ${escapeHtml(item.notificationVersionId
	                            || "Non disponibile")}</p>

	                    <p><strong>Versione relazione finale:</strong>
	                        ${escapeHtml(item.finalReportVersionId
	                            || "Non ancora generata")}</p>

	                </div>
	            `;

	        });

	    }

	    panel.innerHTML = html;

	}


	// INVIO CLASSIFICAZIONE INIZIALE

	incidentList.addEventListener("submit", async function(event) {

	    const form = event.target.closest(
	        "form[data-initial-classification]"
	    );

	    if (!form) {
	        return;
	    }

	    event.preventDefault();

	    const incidentId = form.dataset.initialClassification;

	    const request = {
	        taxonomyId: form.elements.taxonomyId.value.trim(),
	        entryCode: form.elements.entryCode.value.trim(),
	        description: form.elements.description.value.trim()
	    };

	    try {

	        const response = await fetch(
	            "/api/incidents/" + encodeURIComponent(incidentId)
	            + "/classification",
	            {
	                method: "POST",
	                headers: {
	                    "Content-Type": "application/json"
	                },
	                body: JSON.stringify(request)
	            }
	        );

	        if (!response.ok) {
	            throw new Error(await response.text());
	        }

	        showMessage(
	            "Classificazione iniziale assegnata correttamente!",
	            "green"
	        );

	        await loadClassificationPanel(incidentId);

	    } catch (error) {

	        showMessage("Errore: " + error.message, "red");

	    }

	});


	// INVIO RICLASSIFICAZIONE

	incidentList.addEventListener("submit", async function(event) {

	    const form = event.target.closest(
	        "form[data-reclassification]"
	    );

	    if (!form) {
	        return;
	    }

	    event.preventDefault();

	    const incidentId = form.dataset.reclassification;

	    const request = {
	        taxonomyId: form.elements.taxonomyId.value.trim(),
	        entryCode: form.elements.entryCode.value.trim(),
	        description: form.elements.description.value.trim(),
	        reason: form.elements.reason.value.trim()
	    };

	    try {

	        const response = await fetch(
	            "/api/incidents/" + encodeURIComponent(incidentId)
	            + "/reclassifications",
	            {
	                method: "POST",
	                headers: {
	                    "Content-Type": "application/json"
	                },
	                body: JSON.stringify(request)
	            }
	        );

	        if (!response.ok) {
	            throw new Error(await response.text());
	        }

	        showMessage(
	            "Riclassificazione registrata correttamente!",
	            "green"
	        );

	        await loadClassificationPanel(incidentId);

	    } catch (error) {

	        showMessage("Errore: " + error.message, "red");

	    }

	});

	
	
});




// CARICAMENTO INIZIALE
loadIncidents();
loadSignificanceRules();
