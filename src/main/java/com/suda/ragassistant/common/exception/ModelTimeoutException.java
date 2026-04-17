package com.suda.ragassistant.common.exception;

import com.suda.ragassistant.common.api.ErrorCode;
import org.springframework.http.HttpStatus;

public class ModelTimeoutException extends BusinessException {

    public ModelTimeoutException(String message) {
        super(ErrorCode.MODEL_TIMEOUT, message, HttpStatus.GATEWAY_TIMEOUT);
    }
}
