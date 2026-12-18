package edu.sst.independentmakersmarketplace.entity;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Represents an independent maker's storefront profile.
 */
@Entity
@Table(
        name = "seller_profiles",
        uniqueConstraints = @UniqueConstraint(name = "uk_seller_profiles_email", columnNames = "email")
)
public class SellerProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "shop_name", nullable = false, length = 120)
    private String shopName;

    @Column(name = "email", nullable = false, length = 255)
    private String email;

    @Column(name = "shop_description", length = 2000)
    private String shopDescription;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "seller_maker_categories", joinColumns = @JoinColumn(name = "seller_profile_id"))
    @Column(name = "category", nullable = false, length = 100)
    private Set<String> makerCategories = new LinkedHashSet<>();

    public SellerProfile() {
    }

    public SellerProfile(String shopName, String email, String shopDescription, Set<String> makerCategories) {
        this.shopName = shopName;
        this.email = email;
        this.shopDescription = shopDescription;
        setMakerCategories(makerCategories);
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getShopName() {
        return shopName;
    }

    public void setShopName(String shopName) {
        this.shopName = shopName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getShopDescription() {
        return shopDescription;
    }

    public void setShopDescription(String shopDescription) {
        this.shopDescription = shopDescription;
    }

    public Set<String> getMakerCategories() {
        return makerCategories;
    }

    public void setMakerCategories(Set<String> makerCategories) {
        this.makerCategories.clear();
        if (makerCategories != null) {
            this.makerCategories.addAll(makerCategories);
        }
    }
}
