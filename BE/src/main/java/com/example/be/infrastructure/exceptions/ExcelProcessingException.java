package com.example.be.infrastructure.exceptions;

import org.springframework.http.HttpStatus;

public class ExcelProcessingException extends BusinessException {

    public ExcelProcessingException(String message) {
        super(ErrorCode.EXCEL_PROCESSING, message, HttpStatus.INTERNAL_SERVER_ERROR, null, null, null);
    }

    public ExcelProcessingException(String message, Throwable cause) {
        super(ErrorCode.EXCEL_PROCESSING, message, HttpStatus.INTERNAL_SERVER_ERROR, null, null, cause);
    }
}
