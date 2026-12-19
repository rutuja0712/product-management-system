package com.stockroom.exception;

import org.springframework.http.HttpStatus;

/**
 * Thrown when creating or updating a resource violates uniqueness constraints.
 */
public class DuplicateResourceException extends BusinessException {

    private static final long serialVersionUID = 1L;

	public DuplicateResourceException(String message) {
        super(HttpStatus.CONFLICT, message);
    }
}
