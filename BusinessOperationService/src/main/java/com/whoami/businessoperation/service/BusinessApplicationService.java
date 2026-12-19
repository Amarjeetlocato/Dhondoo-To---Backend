package com.whoami.businessoperation.service;

import com.whoami.businessoperation.dto.request.CreateBusinessApplicationRequest;
import com.whoami.businessoperation.dto.response.BusinessApplicationResponse;

public interface BusinessApplicationService {

    BusinessApplicationResponse createApplication(
            CreateBusinessApplicationRequest request
    );

    BusinessApplicationResponse getApplication(
            String businessId
    );

}