package edu.sst.independentmakersmarketplace.dto;

import java.util.Set;

/**
 * Response payload representing a seller profile.
 */
public record SellerProfileResponse(
        Long id,
        String shopName,
        String email,
        String shopDescription,
        Set<String> makerCategories
) {
}
