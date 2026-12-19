package com.whoami.businessoperation.service.impl;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.whoami.businessoperation.domain.entity.BusinessApplication;
import com.whoami.businessoperation.domain.entity.BusinessDocument;
import com.whoami.businessoperation.domain.entity.BusinessVerification;
import com.whoami.businessoperation.domain.enums.AuditAction;
import com.whoami.businessoperation.domain.enums.BusinessApplicationStatus;
import com.whoami.businessoperation.domain.enums.BusinessOperationalStatus;
import com.whoami.businessoperation.domain.enums.DocumentStatus;
import com.whoami.businessoperation.domain.enums.VerificationStatus;
import com.whoami.businessoperation.dto.request.UploadBusinessDocumentRequest;
import com.whoami.businessoperation.dto.response.BusinessDocumentResponse;
import com.whoami.businessoperation.kafka.BusinessEventProducer;
import com.whoami.businessoperation.repository.BusinessApplicationRepository;
import com.whoami.businessoperation.repository.BusinessDocumentRepository;
import com.whoami.businessoperation.repository.BusinessVerificationRepository;
import com.whoami.businessoperation.service.BusinessAuditService;
import com.whoami.businessoperation.service.BusinessDocumentService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional
public class BusinessDocumentServiceImpl
        implements BusinessDocumentService {

    private final BusinessDocumentRepository businessDocumentRepository;
    private final BusinessVerificationRepository businessVerificationRepository;
    private final BusinessApplicationRepository businessApplicationRepository;
    private final BusinessAuditService businessAuditService;
    private final BusinessEventProducer businessEventProducer;
    @Override
    public BusinessDocumentResponse uploadDocument(
            UploadBusinessDocumentRequest request) {

        if (request.getVerificationId() == null || request.getVerificationId().isBlank()) {
            throw new IllegalArgumentException("Verification ID is required");
        }

        BusinessVerification verification = businessVerificationRepository.findByVerificationId(request.getVerificationId())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Business verification not found for verificationId: " + request.getVerificationId()
                ));

        BusinessDocument document =
                new BusinessDocument();

        document.setBusinessId(
                request.getBusinessId()
        );

        document.setApplicationId(
                verification.getApplicationId()
        );

        document.setVerificationId(
                request.getVerificationId()
        );

        document.setDocumentType(
                request.getDocumentType()
        );

        document.setDocumentUrl(
                request.getDocumentUrl()
        );

        document.setDocumentName(
                request.getDocumentName()
        );

        document.setDocumentNumber(
                request.getDocumentNumber()
        );

        document.setExpiryDate(
                request.getExpiryDate()
        );

        document.setDocumentStatus(
                DocumentStatus.PENDING
        );

        document.setSubmittedAt(
                LocalDateTime.now()
        );

        BusinessDocument saved =
                businessDocumentRepository.save(document);

        // Update verification status to DOCUMENT_UPLOADED if currently PAYMENT_COMPLETED
        businessVerificationRepository.findByBusinessId(saved.getBusinessId()).ifPresent(v -> {
            if (v.getVerificationStatus() == VerificationStatus.PAYMENT_COMPLETED ||
                v.getVerificationStatus() == VerificationStatus.DOCUMENT_UPLOAD_REQUIRED) {
                v.setVerificationStatus(VerificationStatus.DOCUMENT_UPLOADED);
                businessVerificationRepository.save(v);
            }
        });

        businessAuditService.log(
                saved.getBusinessId(),
                saved.getApplicationId(),
                AuditAction.DOCUMENT_UPLOADED,
                null,
                "BUSINESS_OWNER",
                "Business document uploaded",
                null,
                null
        );
        
        
        businessEventProducer.publishDocumentUploadedEvent(
                saved,
                null,
                "Business document uploaded"
        );

        return mapToResponse(saved);
    }

    @Transactional(readOnly = true)
    public BusinessDocumentResponse getDocument(
            String documentId) {

        BusinessDocument document =
                getDocumentEntity(documentId);

        return mapToResponse(document);
    }

    @Override
    @Transactional(readOnly = true)
    public List<BusinessDocumentResponse> getBusinessDocuments(
            String businessId) {

        return businessDocumentRepository
                .findByBusinessId(businessId)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    public BusinessDocumentResponse updateDocumentStatus(
            String documentId,
            DocumentStatus status,
            String rejectionReason,
            String reviewedBy) {

        BusinessDocument document =
                getDocumentEntity(documentId);

        document.setDocumentStatus(status);
        document.setRejectionReason(rejectionReason);
        document.setReviewedAt(LocalDateTime.now());

        BusinessDocument saved =
                businessDocumentRepository.save(document);

        AuditAction auditAction;
        String description;

        if (status == DocumentStatus.APPROVED) {

            auditAction =
                    AuditAction.DOCUMENT_APPROVED;

            description =
                    "Business document approved";

            // Update verification status to DOCUMENT_APPROVED to unlock Step 3!
            businessVerificationRepository.findByBusinessId(saved.getBusinessId()).ifPresent(v -> {
                v.setVerificationStatus(VerificationStatus.DOCUMENT_APPROVED);
                businessVerificationRepository.save(v);
            });

            // Auto-approve Application when Document is Approved
            businessApplicationRepository.findByBusinessId(saved.getBusinessId()).ifPresent(app -> {
                app.setApplicationStatus(BusinessApplicationStatus.APPROVED);
                app.setOperationalStatus(BusinessOperationalStatus.ACTIVE);
                app.setApprovedAt(LocalDateTime.now());
                businessApplicationRepository.save(app);
            });

            businessAuditService.log(
                    saved.getBusinessId(),
                    saved.getApplicationId(),
                    auditAction,
                    reviewedBy,
                    "ADMIN",
                    description,
                    null,
                    null
            );

            businessEventProducer.publishDocumentApprovedEvent(
                    saved,
                    reviewedBy,
                    "ADMIN",
                    description
            );

        } else if (status == DocumentStatus.REJECTED) {

            auditAction =
                    AuditAction.DOCUMENT_REJECTED;

            description =
                    "Business document rejected";

            String reason =
                    rejectionReason != null
                            ? rejectionReason
                            : description;

            businessVerificationRepository.findByBusinessId(saved.getBusinessId()).ifPresent(v -> {
                v.setVerificationStatus(VerificationStatus.REJECTED);
                v.setReviewerComment(reason);
                businessVerificationRepository.save(v);
            });

            businessAuditService.log(
                    saved.getBusinessId(),
                    saved.getApplicationId(),
                    auditAction,
                    reviewedBy,
                    "ADMIN",
                    reason,
                    null,
                    null
            );

            businessEventProducer.publishDocumentRejectedEvent(
                    saved,
                    reviewedBy,
                    "ADMIN",
                    reason
            );

        } else if (status == DocumentStatus.REUPLOAD_REQUIRED) {

            auditAction =
                    AuditAction.REUPLOAD_REQUESTED;

            description =
                    "Business document reupload required";

            String reason =
                    rejectionReason != null
                            ? rejectionReason
                            : description;

            businessVerificationRepository.findByBusinessId(saved.getBusinessId()).ifPresent(v -> {
                v.setVerificationStatus(VerificationStatus.REUPLOAD_REQUIRED);
                v.setReviewerComment(reason);
                businessVerificationRepository.save(v);
            });

            businessAuditService.log(
                    saved.getBusinessId(),
                    saved.getApplicationId(),
                    auditAction,
                    reviewedBy,
                    "ADMIN",
                    reason,
                    null,
                    null
            );

            businessEventProducer
                    .publishDocumentReuploadRequiredEvent(
                            saved,
                            reviewedBy,
                            "ADMIN",
                            reason
                    );

        } else {

            auditAction =
                    AuditAction.DOCUMENT_UPDATED;

            description =
                    "Document status updated to " + status;

            businessAuditService.log(
                    saved.getBusinessId(),
                    saved.getApplicationId(),
                    auditAction,
                    reviewedBy,
                    "ADMIN",
                    description,
                    null,
                    null
            );
        }

        return mapToResponse(saved);
    }

    @Override
    public void deleteDocument(
            String documentId) {

        BusinessDocument document =
                getDocumentEntity(documentId);

        String businessId =
                document.getBusinessId();

        String applicationId =
                document.getApplicationId();

        businessDocumentRepository.delete(document);

        businessAuditService.log(
                businessId,
                applicationId,
                AuditAction.DOCUMENT_UPDATED,
                null,
                "BUSINESS_OWNER",
                "Business document deleted",
                null,
                null
        );
    }

    private BusinessDocument getDocumentEntity(
            String documentId) {

        return businessDocumentRepository
                .findByDocumentId(documentId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Business document not found: "
                                        + documentId
                        ));
    }

    
    private BusinessDocumentResponse mapToResponse(
            BusinessDocument document) {

        BusinessDocumentResponse response =
                new BusinessDocumentResponse();

        response.setDocumentId(
                document.getDocumentId()
        );

        response.setBusinessId(
                document.getBusinessId()
        );

        response.setApplicationId(
                document.getApplicationId()
        );

        response.setVerificationId(
                document.getVerificationId()
        );

        response.setDocumentType(
                document.getDocumentType()
        );

        response.setDocumentUrl(
                document.getDocumentUrl()
        );

        response.setDocumentName(
                document.getDocumentName()
        );

        response.setDocumentNumber(
                document.getDocumentNumber()
        );

        response.setDocumentStatus(
                document.getDocumentStatus()
        );

        response.setExpiryDate(
                document.getExpiryDate()
        );

        response.setRejectionReason(
                document.getRejectionReason()
        );

        response.setSubmittedAt(
                document.getSubmittedAt()
        );

        response.setReviewedAt(
                document.getReviewedAt()
        );

        response.setCreatedAt(
                document.getCreatedAt()
        );

        response.setUpdatedAt(
                document.getUpdatedAt()
        );

        return response;
    }
}