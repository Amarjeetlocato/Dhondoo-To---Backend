package com.whoami.launch.entity;

import java.util.List;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.whoami.launch.enums.ProductVisibility;
import com.whoami.launch.enums.StockStatus;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "products")
@Data
@AllArgsConstructor
@NoArgsConstructor
public class Product {

    /**
     * Internal database primary key.
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * Public product identity.
     * Example: PRODUCT_A7K92M4X
     */
    @Column(
            unique = true,
            nullable = false,
            updatable = false,
            length = 30
    )
    private String productId;

    /**
     * Business to which this product belongs.
     * Example: BUSINESS_A7K92M4X
     */
    @JsonProperty("businessId")
    @JsonAlias({"shopId", "businessId"})
    @Column(
            nullable = false,
            length = 30
    )
    private String businessId;

    @JsonProperty("productName")
    @JsonAlias({"name", "productName", "title"})
    @Column(
            nullable = false,
            length = 150
    )
    private String productName;
    
    @JsonProperty("productImages")
    @JsonAlias({"images", "productImages", "imageUrls"})
    @ElementCollection
    @CollectionTable(
            name = "product_images",
            joinColumns = @JoinColumn(name = "product_id")
    )
    @Column(name = "image_url")
    private List<String> productImages;

    @JsonProperty("productDescription")
    @JsonAlias({"description", "productDescription"})
    @Column(columnDefinition = "TEXT")
    private String productDescription;

    @JsonProperty("productPrice")
    @JsonAlias({"price", "productPrice"})
    private Double productPrice;

    private Integer quantity;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StockStatus stockStatus = StockStatus.AVAILABLE;

    private String quality;

    private String orderType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ProductVisibility visibility = ProductVisibility.PUBLIC;

    private String badges;

    @JsonProperty("category")
    private String category;

    @JsonProperty("imageUrl")
    public String getImageUrl() {
        if (productImages != null && !productImages.isEmpty()) {
            return productImages.get(0);
        }
        return null;
    }

    @JsonProperty("imageUrl")
    public void setImageUrl(String imageUrl) {
        if (imageUrl != null && !imageUrl.isBlank()) {
            if (this.productImages == null) {
                this.productImages = new java.util.ArrayList<>();
            }
            if (!this.productImages.contains(imageUrl)) {
                this.productImages.add(0, imageUrl);
            }
        }
    }

    @PrePersist
    protected void prePersist() {

        if (productId == null) {
            productId = "PRODUCT_" +
                    UUID.randomUUID()
                            .toString()
                            .replace("-", "")
                            .substring(0, 12)
                            .toUpperCase();
        }
    }
}
