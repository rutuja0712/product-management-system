package com.stockroom.exception;

import org.springframework.http.HttpStatus;

/**
 * Thrown when requested quantity exceeds available inventory.
 */
public class InsufficientInventoryException extends BusinessException {

    private static final long serialVersionUID = 1L;

	public InsufficientInventoryException(String message) {
        super(HttpStatus.CONFLICT, message);
    }
}
