package edu.sst.independentmakersmarketplace.dto;

import java.util.Set;

/**
 * Partial update payload for a seller profile.
 * Tracks property presence separately from {@code null} values so omitted properties
 * preserve existing state while explicit {@code null} values on required fields are rejected.
 */
public class SellerProfilePatchRequest {

    private String shopName;
    private boolean shopNameProvided;

    private String email;
    private boolean emailProvided;

    private String shopDescription;
    private boolean shopDescriptionProvided;

    private Set<String> makerCategories;
    private boolean makerCategoriesProvided;

    public String getShopName() {
        return shopName;
    }

    public void setShopName(String shopName) {
        this.shopName = shopName;
        this.shopNameProvided = true;
    }

    public boolean isShopNameProvided() {
        return shopNameProvided;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
        this.emailProvided = true;
    }

    public boolean isEmailProvided() {
        return emailProvided;
    }

    public String getShopDescription() {
        return shopDescription;
    }

    public void setShopDescription(String shopDescription) {
        this.shopDescription = shopDescription;
        this.shopDescriptionProvided = true;
    }

    public boolean isShopDescriptionProvided() {
        return shopDescriptionProvided;
    }

    public Set<String> getMakerCategories() {
        return makerCategories;
    }

    public void setMakerCategories(Set<String> makerCategories) {
        this.makerCategories = makerCategories;
        this.makerCategoriesProvided = true;
    }

    public boolean isMakerCategoriesProvided() {
        return makerCategoriesProvided;
    }
}
