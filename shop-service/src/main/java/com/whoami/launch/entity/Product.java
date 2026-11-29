package com.whoami.launch.entity;

import java.util.List;
import java.util.UUID;
import com.whoami.launch.enums.ProductVisibility;
import com.whoami.launch.enums.StockStatus;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "products")
@Data
@AllArgsConstructor
@NoArgsConstructor
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false, updatable = false, length = 30)
    private String productId;

    @Column(nullable = false, length = 30)
    private String businessId;

    @Column(nullable = false, length = 150)
    private String name;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(
            name = "product_images",
            joinColumns = @JoinColumn(name = "product_id")
    )
    @Column(name = "image_url", nullable = false)
    private List<String> images;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String description;

    @Column(nullable = false)
    private Double price;

    @Column(nullable = false)
    private Integer quantity;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StockStatus stock = StockStatus.AVAILABLE;

    @Column(nullable = false)
    private String quality;

    @Column(nullable = false)
    private String orderType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ProductVisibility visibility = ProductVisibility.PUBLIC;

    @Column(nullable = false)
    private String badges;

    @Column(nullable = false)
    private String category;

    @PrePersist
    protected void prePersist() {
        if (productId == null) {
            productId = "PRODUCT_" + UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase();
        }
    }

    // Compatibility getters & setters for services, events, and consumers
    public String getProductName() { return name; }
    public void setProductName(String productName) { this.name = productName; }

    public Double getProductPrice() { return price; }
    public void setProductPrice(Double productPrice) { this.price = productPrice; }

    public String getProductDescription() { return description; }
    public void setProductDescription(String productDescription) { this.description = productDescription; }

    public List<String> getProductImages() { return images; }
    public void setProductImages(List<String> productImages) { this.images = productImages; }

    public StockStatus getStockStatus() { return stock; }
    public void setStockStatus(StockStatus stockStatus) { this.stock = stockStatus; }
}
