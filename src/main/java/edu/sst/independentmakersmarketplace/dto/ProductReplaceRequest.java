package edu.sst.independentmakersmarketplace.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.Set;

/**
 * Request payload for replacing the complete editable state of an existing product listing.
 */
public record ProductReplaceRequest(
        @NotBlank(message = "productName must not be blank")
        @Size(max = 150, message = "productName must be at most 150 characters")
        String productName,

        @Size(max = 2000, message = "description must be at most 2000 characters")
        String description,

        Set<
                @NotBlank(message = "categoryTags entries must not be blank")
                @Size(max = 100, message = "categoryTags entries must be at most 100 characters")
                String> categoryTags,

        @NotNull(message = "ownerId is required")
        @Positive(message = "ownerId must be a positive number")
        Long ownerId
) {
}
