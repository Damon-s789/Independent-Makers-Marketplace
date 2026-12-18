package edu.sst.independentmakersmarketplace.dto;

import java.util.Set;

/**
 * Response payload representing a product listing with its owning seller identifier.
 */
public record ProductResponse(
        Long id,
        String productName,
        String description,
        Set<String> categoryTags,
        Long ownerId
) {
}
