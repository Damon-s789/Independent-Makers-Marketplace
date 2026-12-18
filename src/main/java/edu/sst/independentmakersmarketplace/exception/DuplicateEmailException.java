package edu.sst.independentmakersmarketplace.exception;

/**
 * Thrown when creating or updating a seller profile with an email address already in use.
 */
public class DuplicateEmailException extends RuntimeException {

    public DuplicateEmailException(String message) {
        super(message);
    }
}
