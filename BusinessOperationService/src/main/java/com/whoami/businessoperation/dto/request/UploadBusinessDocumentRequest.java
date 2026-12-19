package com.whoami.businessoperation.dto.request;

import com.whoami.businessoperation.domain.enums.DocumentType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.time.LocalDate;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UploadBusinessDocumentRequest {

    @NotBlank(message = "Business ID is required")
    private String businessId;

    @NotBlank(message = "Verification ID is required")
    private String verificationId;

    public String getVerificationId() {
        return verificationId;
    }

    public void setVerificationId(String verificationId) {
        this.verificationId = verificationId;
    }

    @NotNull(message = "Document type is required")
    private DocumentType documentType;

    @NotBlank(message = "Document URL is required")
    private String documentUrl;

    private String documentName;

    private String documentNumber;

    private LocalDate expiryDate;
}