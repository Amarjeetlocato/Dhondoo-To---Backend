package com.whoami.businessoperation.domain.entity;

import com.whoami.businessoperation.domain.enums.DocumentStatus;
import com.whoami.businessoperation.domain.enums.DocumentType;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(
        name = "business_documents",
        indexes = {
                @Index(
                        name = "idx_business_document_document_id",
                        columnList = "document_id"
                ),
                @Index(
                        name = "idx_business_document_business_id",
                        columnList = "business_id"
                ),
                @Index(
                        name = "idx_business_document_application_id",
                        columnList = "application_id"
                ),
                @Index(
                        name = "idx_business_document_verification_id",
                        columnList = "verification_id"
                ),
                @Index(
                        name = "idx_business_document_status",
                        columnList = "document_status"
                )
        }
)
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BusinessDocument {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(
            name = "document_id",
            unique = true,
            nullable = false,
            updatable = false,
            length = 100
    )
    private String documentId;

    @Column(
            name = "business_id",
            nullable = false,
            length = 100
    )
    private String businessId;

    @Column(
            name = "application_id",
            nullable = false,
            length = 100
    )
    private String applicationId;

    @Column(
            name = "verification_id",
            nullable = false,
            length = 100
    )
    private String verificationId;

    public String getVerificationId() {
        return verificationId;
    }

    public void setVerificationId(String verificationId) {
        this.verificationId = verificationId;
    }

    @Enumerated(EnumType.STRING)
    @Column(name = "document_type", nullable = false, length = 100)
    private DocumentType documentType;

    @Column(name = "document_url", nullable = false, length = 1000)
    private String documentUrl;

    @Column(name = "document_name", length = 255)
    private String documentName;

    @Column(name = "document_number", length = 100)
    private String documentNumber;

    @Enumerated(EnumType.STRING)
    @Column(name = "document_status", nullable = false, length = 100)
    @Builder.Default
    private DocumentStatus documentStatus = DocumentStatus.PENDING;

    private LocalDate expiryDate;

    @Column(length = 1000)
    private String rejectionReason;

    private LocalDateTime submittedAt;

    private LocalDateTime reviewedAt;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {

        LocalDateTime now = LocalDateTime.now();

        if (documentId == null) {
            documentId = "DOCUMENT_" +
                    UUID.randomUUID()
                            .toString()
                            .replace("-", "")
                            .substring(0, 12)
                            .toUpperCase();
        }

        if (createdAt == null) {
            createdAt = now;
        }

        if (updatedAt == null) {
            updatedAt = now;
        }

        if (submittedAt == null) {
            submittedAt = now;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}