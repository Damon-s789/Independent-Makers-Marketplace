package edu.sst.independentmakersmarketplace.exception;

/**
 * Thrown when a request contains invalid input or violates PATCH semantics.
 */
public class BadRequestException extends RuntimeException {

    public BadRequestException(String message) {
        super(message);
    }
}
