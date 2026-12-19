package com.stockroom.exception;

import org.springframework.http.HttpStatus;

/**
 * Thrown when an authenticated caller attempts an action outside their role or resource ownership.
 */
public class UnauthorizedOperationException extends BusinessException {

    private static final long serialVersionUID = 1L;

	public UnauthorizedOperationException(String message) {
        super(HttpStatus.FORBIDDEN, message);
    }
}
