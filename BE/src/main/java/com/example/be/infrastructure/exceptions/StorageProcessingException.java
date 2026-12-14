package com.example.be.infrastructure.exceptions;

import org.springframework.http.HttpStatus;

public class StorageProcessingException extends BaseApplicationException {

    public StorageProcessingException(String message) {
        super(ErrorCode.STORAGE_PROCESSING, message, HttpStatus.INTERNAL_SERVER_ERROR, null, null, null, null, null);
    }

    public StorageProcessingException(String message, Throwable cause) {
        super(ErrorCode.STORAGE_PROCESSING, message, HttpStatus.INTERNAL_SERVER_ERROR, null, null, null, null, cause);
    }
}
