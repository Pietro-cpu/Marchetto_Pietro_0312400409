package it.tesi.nis2.service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.openpdf.text.Chunk;
import org.openpdf.text.Document;
import org.openpdf.text.Element;
import org.openpdf.text.Font;
import org.openpdf.text.FontFactory;
import org.openpdf.text.HeaderFooter;
import org.openpdf.text.PageSize;
import org.openpdf.text.Paragraph;
import org.openpdf.text.Phrase;
import org.openpdf.text.Rectangle;
import org.openpdf.text.pdf.PdfPCell;
import org.openpdf.text.pdf.PdfPTable;
import org.openpdf.text.pdf.PdfWriter;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.SerializationFeature;

import it.tesi.nis2.entity.ObligationDocument;
import it.tesi.nis2.entity.ObligationDocumentVersion;
import it.tesi.nis2.entity.ObligationType;
import it.tesi.nis2.util.Hashing;
import it.tesi.nis2.validation.ObligationField;

/**
 * Esportazione di una versione di documento in formato strutturato (JSON) e
 * stampabile (PDF). Entrambi i formati riportano identificativo e hash
 * SHA-256 della versione, così il PDF stampato è riconducibile in modo
 * univoco al contenuto memorizzato.
 */
@Service
public class DocumentExportService {

    /**
     * Identificativo del formato di esportazione JSON, scritto in ogni file esportato.
     */
    public static final String EXPORT_FORMAT = "nis2-csirt-export/1";

    private static final TypeReference<LinkedHashMap<String, Object>> MAP_TYPE =
        new TypeReference<>() {};

    private final ObjectMapper objectMapper;
    private final Clock clock;

    public DocumentExportService(ObjectMapper objectMapper, Clock clock) {
        this.objectMapper = objectMapper;
        this.clock = clock;
    }

    /**
     * Verifica di integrità: ricalcola l'impronta SHA-256 del contenuto memorizzato e la confronta
     * con quella registrata al salvataggio. Se qualcuno avesse alterato il contenuto nel database,
     * le due impronte non coinciderebbero.
     */
    public static boolean verifyIntegrity(ObligationDocumentVersion version) {
        return Hashing.sha256(version.getContent()).equals(version.getContentSha256());
    }

    /**
     * Struttura dell'esportazione JSON: dati del documento, dati della versione (con hash ed esito
     * della verifica di integrità) e contenuto completo dell'adempimento.
     */
    @Transactional(readOnly = true)
    public Map<String, Object> toStructured(ObligationDocumentVersion version) {

        ObligationDocument document = version.getDocument();

        Map<String, Object> exportDoc = new LinkedHashMap<>();
        exportDoc.put("exportFormat", EXPORT_FORMAT);
        exportDoc.put("exportedAt", OffsetDateTime.now(clock).toString());

        Map<String, Object> documentInfo = new LinkedHashMap<>();
        documentInfo.put("id", document.getId().toString());
        documentInfo.put("incidentId", document.getIncident().getId().toString());
        documentInfo.put("obligationType", document.getObligationType().name());
        documentInfo.put("status", document.getStatus().name());
        documentInfo.put("dueAt", str(document.getDueAt()));
        documentInfo.put("transmittedAt", str(document.getTransmittedAt()));
        documentInfo.put("transmittedLate", document.getTransmittedLate());
        documentInfo.put("transmittedVersionId", str(document.getTransmittedVersionId()));
        exportDoc.put("document", documentInfo);

        Map<String, Object> versionInfo = new LinkedHashMap<>();
        versionInfo.put("id", version.getId().toString());
        versionInfo.put("versionNumber", version.getVersionNumber());
        versionInfo.put("finalized", version.isFinalized());
        versionInfo.put("createdAt", version.getCreatedAt().toString());
        versionInfo.put("contentSha256", version.getContentSha256());
        versionInfo.put("integrityVerified", verifyIntegrity(version));
        exportDoc.put("version", versionInfo);

        exportDoc.put("content", objectMapper.readValue(version.getContent(), MAP_TYPE));

        return exportDoc;
    }

    /**
     * Esportazione in JSON indentato, leggibile anche da una persona.
     */
    @Transactional(readOnly = true)
    public byte[] toJson(ObligationDocumentVersion version) {
        return objectMapper.writer(SerializationFeature.INDENT_OUTPUT)
            .writeValueAsBytes(toStructured(version));
    }

    /**
     * Esportazione in PDF stampabile con OpenPDF: intestazione con il tipo di adempimento, tabella
     * dei metadati, tabella dei campi nell'ordine del catalogo e, per la relazione finale, lo storico
     * della classificazione. Ogni pagina riporta in fondo identificativo e hash della versione, così
     * un foglio stampato è riconducibile al contenuto memorizzato.
     */
    @Transactional(readOnly = true)
    @SuppressWarnings("unchecked")
    public byte[] toPdf(ObligationDocumentVersion version) {

        ObligationDocument document = version.getDocument();
        ObligationType type = document.getObligationType();
        Map<String, Object> content = objectMapper.readValue(version.getContent(), MAP_TYPE);
        Map<String, Object> fields = (Map<String, Object>) content.getOrDefault("fields", Map.of());

        Font title = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 15);
        Font heading = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11);
        Font normal = FontFactory.getFont(FontFactory.HELVETICA, 9);
        Font small = FontFactory.getFont(FontFactory.HELVETICA, 7, Color.DARK_GRAY);
        Font warning = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11, new Color(180, 0, 0));

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document pdf = new Document(PageSize.A4, 40, 40, 40, 40);
        PdfWriter.getInstance(pdf, out);

        // Piè di pagina su ogni pagina: versione, hash e numero di pagina
        HeaderFooter pageFooter = new HeaderFooter(new Phrase(
            "Versione " + version.getId() + " - SHA-256 " + version.getContentSha256()
                + (verifyIntegrity(version) ? " (integrità verificata)" : " (INTEGRITÀ NON VERIFICATA)")
                + " - pag. ", small), true);
        pageFooter.setBorder(Rectangle.TOP);
        pageFooter.setAlignment(Element.ALIGN_LEFT);
        pdf.setFooter(pageFooter);

        pdf.open();

        pdf.addTitle(titleOf(type));
        pdf.add(new Paragraph(titleOf(type), title));
        pdf.add(new Paragraph(
            "Comunicazione al CSIRT Italia ai sensi del D.Lgs. 138/2024 (NIS2)", normal));
        pdf.add(Chunk.NEWLINE);

        // Una bozza è marcata in modo evidente per non confonderla con il documento da trasmettere
        if (!version.isFinalized()) {
            pdf.add(new Paragraph("BOZZA - documento non finalizzato, non trasmissibile", warning));
            pdf.add(Chunk.NEWLINE);
        }

        PdfPTable meta = table(normal);
        row(meta, "Identificativo documento", document.getId().toString(), normal);
        row(meta, "Identificativo incidente", document.getIncident().getId().toString(), normal);
        row(meta, "Versione", version.getVersionNumber() + " (" + version.getId() + ")", normal);
        row(meta, "Stato documento", document.getStatus().name(), normal);
        row(meta, "Termine", display(str(document.getDueAt())), normal);
        row(meta, "Trasmesso il", display(str(document.getTransmittedAt())), normal);
        pdf.add(meta);
        pdf.add(Chunk.NEWLINE);

        pdf.add(new Paragraph("Contenuto dell'adempimento", heading));
        PdfPTable body = table(normal);
        for (ObligationField field : ObligationField.applicableTo(type)) {
            row(body, field.getLabel(), display(fields.get(field.getKey())), normal);
        }
        pdf.add(body);

        // Requisito della traccia: la relazione finale espone classificazione precedente, nuova,
        // momento e motivazione di ogni riclassificazione
        if (type == ObligationType.FINAL_REPORT) {

            List<Map<String, Object>> history =
                (List<Map<String, Object>>) content.getOrDefault("classificationHistory", List.of());

            pdf.add(Chunk.NEWLINE);
            pdf.add(new Paragraph("Storico della classificazione", heading));

            if (history.isEmpty()) {
                pdf.add(new Paragraph(
                    "Nessuna riclassificazione: la classificazione è invariata rispetto alla notifica.",
                    normal));
            }

            for (Map<String, Object> item : history) {
                PdfPTable h = table(normal);
                row(h, "Classificazione precedente",
                    item.get("previousTaxonomyId") + " / " + item.get("previousEntryCode")
                        + " - " + display(item.get("previousDescription")), normal);
                row(h, "Nuova classificazione",
                    item.get("newTaxonomyId") + " / " + item.get("newEntryCode")
                        + " - " + display(item.get("newDescription")), normal);
                row(h, "Momento del cambiamento", display(item.get("reclassifiedAt")), normal);
                row(h, "Motivazione", display(item.get("reason")), normal);
                row(h, "Dopo la notifica 72h",
                    Boolean.TRUE.equals(item.get("afterNotificationTransmitted"))
                        ? "Sì - versione notifica trasmessa: " + item.get("notificationVersionId")
                        : "No", normal);
                pdf.add(h);
                pdf.add(Chunk.NEWLINE);
            }
        }

        pdf.add(new Paragraph("Generato il " + OffsetDateTime.now(clock), small));

        pdf.close();
        return out.toByteArray();
    }

    /**
     * Nome del file esportato, es. {@code notification_72h-v2.pdf}.
     */
    public static String fileName(ObligationDocumentVersion version, String extension) {
        return version.getDocument().getObligationType().name().toLowerCase()
            + "-v" + version.getVersionNumber() + "." + extension;
    }

    /**
     * Titolo del documento per ciascun adempimento.
     */
    private static String titleOf(ObligationType type) {
        return switch (type) {
            case PRE_NOTIFICATION -> "Pre-notifica di incidente significativo (24 ore)";
            case NOTIFICATION_72H -> "Notifica di incidente significativo (72 ore)";
            case FINAL_REPORT -> "Relazione finale sull'incidente significativo";
        };
    }

    /**
     * Tabella a due colonne (etichetta, valore) usata in tutto il PDF.
     */
    private static PdfPTable table(Font font) {
        PdfPTable t = new PdfPTable(new float[] {35, 65});
        t.setWidthPercentage(100);
        t.setSpacingBefore(4);
        return t;
    }

    /**
     * Aggiunge una riga etichetta/valore alla tabella.
     */
    private static void row(PdfPTable table, String label, String value, Font font) {
        PdfPCell l = new PdfPCell(new Phrase(label, FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9)));
        l.setBackgroundColor(new Color(235, 240, 248));
        l.setPadding(4);
        PdfPCell v = new PdfPCell(new Phrase(value, font));
        v.setPadding(4);
        table.addCell(l);
        table.addCell(v);
    }

    /**
     * Valore in forma leggibile: trattino per i campi vuoti, Sì/No per i valori booleani.
     */
    private static String display(Object value) {
        if (value == null) return "—";
        if (value instanceof Boolean b) return b ? "Sì" : "No";
        return value.toString();
    }

    /**
     * Valore in forma testuale, oppure null.
     */
    private static String str(Object value) {
        return value == null ? null : value.toString();
    }
}
