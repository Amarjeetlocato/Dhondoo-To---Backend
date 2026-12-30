package com.whoami.launch.entity;

import java.time.LocalTime;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.locato.enums.BusinessStatus;
import com.locato.enums.BusinessType;

import jakarta.persistence.*;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(
        name = "businesses",
        indexes = {
                @Index(name = "idx_businesses_lat_lng", columnList = "latitude, longitude"),
                @Index(name = "idx_businesses_status", columnList = "businessStatus")
        }
)
@Data
@AllArgsConstructor
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class Business {

    /**
     * Internal database primary key.
     * Not shared between microservices.
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * Public business identity.
     * Example: BUSINESS_A7K92M4X
     */
    @JsonProperty("businessId")
    @JsonAlias({"shopId", "businessId", "id"})
    @Column(
            unique = true,
            nullable = false,
            updatable = false,
            length = 30
    )
    private String businessId;

    /**
     * User Registry identity of the business owner.
     *
     * One user can own multiple businesses.
     */
    @Column(
            nullable = false,
            length = 100
    )
    private String userId;

    /**
     * Business name.
     */
    @JsonProperty("businessName")
    @JsonAlias({"shopName", "businessName", "name"})
    @Column(
            nullable = false,
            length = 150
    )
    private String businessName;

    /**
     * Type/category of the business.
     */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private BusinessType businessType;

    /**
     * Public unique URL/search slug.
     */
    @Column(
            nullable = false,
            unique = true,
            length = 150
    )
    private String slug;

    /**
     * Business contact number.
     */
    @JsonProperty("mobileNumber")
    @JsonAlias({"phone", "mobileNumber", "contactNumber"})
    @Column(
            nullable = false,
            unique = true,
            length = 20
    )
    private String mobileNumber;

    /**
     * Business address.
     */
    @Column(
            nullable = false,
            length = 500
    )
    private String address;

    private String village;

    private String block;

    private String district;

    private String state;

    private String country;

    private String pincode;

    /**
     * Location coordinates used for
     * location-based business discovery.
     */
    @Column(nullable = false)
    private Double latitude;

    @Column(nullable = false)
    private Double longitude;

    /**
     * Current business operating status.
     */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private BusinessStatus businessStatus = BusinessStatus.OPEN;

    /**
     * Whether the business accepts orders.
     *
     * CLOSED or SUSPENDED businesses should not
     * accept orders regardless of this value.
     */
    @Column(nullable = false)
    private Boolean acceptingOrders = true;

    /**
     * Whether products/services should be hidden
     * from public discovery when the business is CLOSED.
     *
     * true  -> hide products/services/reels when CLOSED
     * false -> keep them visible but disable ordering
     */
    @Column(nullable = false)
    private Boolean hideProductsWhenClosed = false;

    /**
     * Whether orders are processed automatically.
     */
    @Column(nullable = false)
    private Boolean autoMode = false;

    /**
     * Business operating hours.
     */
    private LocalTime openingTime;

    private LocalTime closingTime;

    /**
     * Payment & Social Media details
     */
    private String upiId;

    @Column(name = "upi_id_2", length = 200)
    private String upiId2;



    @Column(length = 1000)
    private String paymentNotes;

    @Column(length = 4000)
    private String socialLinks;

    @Column(name = "banner_url", columnDefinition = "TEXT")
    private String bannerUrl;

    @Column(name = "business_logo_url", columnDefinition = "TEXT")
    @JsonProperty("businessLogoUrl")
    private String businessLogoUrl;

    public String getBusinessLogoUrl() {
        return businessLogoUrl;
    }

    public void setBusinessLogoUrl(String businessLogoUrl) {
        this.businessLogoUrl = businessLogoUrl;
    }

    /**
     * Daily morning status text / location update posted by shopkeeper.
     */
    @Column(name = "daily_status", length = 1000)
    private String dailyStatus;

    @Column(name = "daily_status_image_url", columnDefinition = "TEXT")
    private String dailyStatusImageUrl;

    @Column(name = "daily_status_bg_color", length = 20)
    private String dailyStatusBgColor;

    @Column(name = "daily_status_time")
    private java.time.LocalDateTime dailyStatusTime;

    /**
     * Generate business identity automatically.
     */
    @PrePersist
    protected void prePersist() {

        if (businessId == null) {
            businessId = "BUSINESS_" +
                    UUID.randomUUID()
                            .toString()
                            .replace("-", "")
                            .substring(0, 12)
                            .toUpperCase();
        }
    }
}
