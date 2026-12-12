package it.tesi.nis2.entity;

import java.time.LocalDateTime;
import java.util.UUID;

import jakarta.persistence.*;

@Entity
@Table(
    name = "obligation_document_versions",
    uniqueConstraints = @UniqueConstraint(
        name = "uk_document_version",
        columnNames = {"document_id", "version_number"}
    )
)
public class ObligationDocumentVersion {

    @Id
    @GeneratedValue
    private UUID id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "document_id", nullable = false)
    private ObligationDocument document;

    @Column(name = "version_number", nullable = false)
    private int versionNumber;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;

    @Column(nullable = false)
    private boolean finalized;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    @PrePersist
    void prePersist() {
        if (id == null) id = UUID.randomUUID();
        if (createdAt == null) createdAt = LocalDateTime.now();
    }

    public UUID getId() { return id; }
    public ObligationDocument getDocument() { return document; }
    public void setDocument(ObligationDocument document) { this.document = document; }
    public int getVersionNumber() { return versionNumber; }
    public void setVersionNumber(int number) { this.versionNumber = number; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public boolean isFinalized() { return finalized; }
    public void setFinalized(boolean finalized) { this.finalized = finalized; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}