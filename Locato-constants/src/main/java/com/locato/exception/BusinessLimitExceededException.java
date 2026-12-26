package com.locato.exception;

public class BusinessLimitExceededException extends RuntimeException {

    private final String errorCode;
    private final String businessId;
    private final String resourceType;
    private final long limit;
    private final long currentCount;

    public BusinessLimitExceededException(
            String errorCode,
            String message,
            String businessId,
            String resourceType,
            long limit,
            long currentCount
    ) {
        super(message);
        this.errorCode = errorCode != null ? errorCode : "LIMIT_REACHED";
        this.businessId = businessId;
        this.resourceType = resourceType;
        this.limit = limit;
        this.currentCount = currentCount;
    }

    public BusinessLimitExceededException(String message) {
        this("LIMIT_REACHED", message, null, null, 0, 0);
    }

    public String getErrorCode() {
        return errorCode;
    }

    public String getBusinessId() {
        return businessId;
    }

    public String getResourceType() {
        return resourceType;
    }

    public long getLimit() {
        return limit;
    }

    public long getCurrentCount() {
        return currentCount;
    }
}
