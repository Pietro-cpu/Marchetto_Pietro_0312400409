package it.tesi.nis2.entity;

import java.time.OffsetDateTime;
import java.util.UUID;

import org.hibernate.annotations.Immutable;

import jakarta.persistence.*;

/**
 * Versione di un documento di adempimento.
 *
 * <p>Ogni salvataggio (bozza o finalizzazione) produce una nuova riga: le
 * versioni non vengono mai modificate né cancellate. {@link Immutable} fa sì
 * che Hibernate non generi UPDATE per questa entità; l'hash SHA-256 del
 * contenuto permette di verificare a posteriori che il documento trasmesso
 * non sia stato alterato.
 */
@Entity
@Immutable
@Table(
    name = "obligation_document_versions",
    uniqueConstraints = @UniqueConstraint(
        name = "uk_document_version",
        columnNames = {"document_id", "version_number"}
    )
)
public class ObligationDocumentVersion {

    @Id
    private UUID id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "document_id", nullable = false, updatable = false)
    private ObligationDocument document;

    /**
     * Numero progressivo della versione all'interno del documento (1, 2, 3...).
     */
    @Column(name = "version_number", nullable = false, updatable = false)
    private int versionNumber;

    /**
     * Contenuto completo del documento in JSON (snapshot di tutti i campi).
     */
    @Column(nullable = false, updatable = false, columnDefinition = "TEXT")
    private String content;

    /**
     * Impronta SHA-256 del contenuto, ricalcolata a ogni consultazione per verificarne l'integrità.
     */
    @Column(name = "content_sha256", nullable = false, updatable = false, length = 64)
    private String contentSha256;

    /**
     * true se è la versione prodotta dalla finalizzazione.
     */
    @Column(nullable = false, updatable = false)
    private boolean finalized;

    @Column(nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    /**
     * Valori iniziali impostati prima del salvataggio.
     */
    @PrePersist
    void prePersist() {
        if (id == null) id = UUID.randomUUID();
        if (createdAt == null) createdAt = OffsetDateTime.now();
    }

    /**
     * Impedisce a Hibernate di cancellare una versione.
     */
    @PreRemove
    void preventRemoval() {
        throw new IllegalStateException(
            "Le versioni dei documenti di adempimento non possono essere eliminate");
    }

    public UUID getId() { return id; }
    public ObligationDocument getDocument() { return document; }
    public void setDocument(ObligationDocument document) { this.document = document; }
    public int getVersionNumber() { return versionNumber; }
    public void setVersionNumber(int number) { this.versionNumber = number; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public String getContentSha256() { return contentSha256; }
    public void setContentSha256(String value) { this.contentSha256 = value; }
    public boolean isFinalized() { return finalized; }
    public void setFinalized(boolean finalized) { this.finalized = finalized; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
}
