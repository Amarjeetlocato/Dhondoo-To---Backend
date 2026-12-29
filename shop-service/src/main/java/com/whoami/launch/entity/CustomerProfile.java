package com.whoami.launch.entity;

import java.util.UUID;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "customer_profiles")
@Data
@AllArgsConstructor
@NoArgsConstructor
public class CustomerProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(
            unique = true,
            nullable = false,
            updatable = false,
            length = 30
    )
    private String customerId;

    @Column(
            nullable = false,
            unique = true,
            length = 30
    )
    private String userId;

    @Column(
            nullable = false,
            length = 100
    )
    private String fullName;

    @Column(
            nullable = false,
            unique = true,
            length = 150
    )
    private String email;

    @Column(columnDefinition = "TEXT")
    private String logoUrl;

    @Column(name = "customer_banner_url", columnDefinition = "TEXT")
    private String customerBannerUrl;

    public String getCustomerBannerUrl() {
        return customerBannerUrl;
    }

    public void setCustomerBannerUrl(String customerBannerUrl) {
        this.customerBannerUrl = customerBannerUrl;
    }

    @PrePersist
    protected void prePersist() {
        if (customerId == null) {
            customerId = "CUSTOMER_" +
                    UUID.randomUUID()
                            .toString()
                            .replace("-", "")
                            .substring(0, 12)
                            .toUpperCase();
        }
    }
}
