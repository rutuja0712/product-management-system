package com.stockroom.exception;

import org.springframework.http.HttpStatus;

/**
 * Thrown when a requested entity does not exist or is not accessible to the caller.
 */
public class ResourceNotFoundException extends BusinessException {

    private static final long serialVersionUID = 1L;

	public ResourceNotFoundException(String message) {
        super(HttpStatus.NOT_FOUND, message);
    }
}
