package com.suda.ragassistant.common.exception;

import com.suda.ragassistant.common.api.ErrorCode;
import org.springframework.http.HttpStatus;

public class ExternalServiceException extends BusinessException {

    public ExternalServiceException(String message) {
        super(ErrorCode.SERVICE_UNAVAILABLE, message, HttpStatus.SERVICE_UNAVAILABLE);
    }
}
