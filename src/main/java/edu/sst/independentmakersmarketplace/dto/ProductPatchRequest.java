package edu.sst.independentmakersmarketplace.dto;

import java.util.Set;

/**
 * Partial update payload for a product listing.
 * Tracks property presence separately from {@code null} values so omitted properties
 * preserve existing state while explicit {@code null} values on required fields are rejected.
 */
public class ProductPatchRequest {

    private String productName;
    private boolean productNameProvided;

    private String description;
    private boolean descriptionProvided;

    private Set<String> categoryTags;
    private boolean categoryTagsProvided;

    private Long ownerId;
    private boolean ownerIdProvided;

    public String getProductName() {
        return productName;
    }

    public void setProductName(String productName) {
        this.productName = productName;
        this.productNameProvided = true;
    }

    public boolean isProductNameProvided() {
        return productNameProvided;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
        this.descriptionProvided = true;
    }

    public boolean isDescriptionProvided() {
        return descriptionProvided;
    }

    public Set<String> getCategoryTags() {
        return categoryTags;
    }

    public void setCategoryTags(Set<String> categoryTags) {
        this.categoryTags = categoryTags;
        this.categoryTagsProvided = true;
    }

    public boolean isCategoryTagsProvided() {
        return categoryTagsProvided;
    }

    public Long getOwnerId() {
        return ownerId;
    }

    public void setOwnerId(Long ownerId) {
        this.ownerId = ownerId;
        this.ownerIdProvided = true;
    }

    public boolean isOwnerIdProvided() {
        return ownerIdProvided;
    }
}
