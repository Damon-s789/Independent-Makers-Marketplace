package edu.sst.independentmakersmarketplace.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.Set;

/**
 * Request payload for replacing the complete editable state of an existing seller profile.
 */
public record SellerProfileReplaceRequest(
        @NotBlank(message = "shopName must not be blank")
        @Size(max = 120, message = "shopName must be at most 120 characters")
        String shopName,

        @NotBlank(message = "email must not be blank")
        @Email(message = "email must be a valid email address")
        @Size(max = 255, message = "email must be at most 255 characters")
        String email,

        @Size(max = 2000, message = "shopDescription must be at most 2000 characters")
        String shopDescription,

        Set<
                @NotBlank(message = "makerCategories entries must not be blank")
                @Size(max = 100, message = "makerCategories entries must be at most 100 characters")
                String> makerCategories
) {
}
