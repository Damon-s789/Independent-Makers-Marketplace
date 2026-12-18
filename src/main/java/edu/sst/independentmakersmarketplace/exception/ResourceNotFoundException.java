package edu.sst.independentmakersmarketplace.exception;

/**
 * Thrown when a requested seller profile, product, or owner cannot be found.
 */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String message) {
        super(message);
    }
}
