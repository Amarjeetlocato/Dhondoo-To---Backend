package com.whoami.launch.entity;

import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonProperty;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "services")
@Data
@AllArgsConstructor
@NoArgsConstructor
public class Service {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(
            unique = true,
            nullable = false,
            updatable = false,
            length = 30
    )
    private String serviceId;

    @JsonProperty("businessId")
    @JsonAlias({"shopId", "businessId"})
    @Column(nullable = false, length = 30)
    private String businessId;

    @JsonProperty("serviceName")
    @JsonAlias({"name", "serviceName", "title"})
    @Column(nullable = false)
    private String serviceName;

    @JsonProperty("thumbnailUrl")
    @JsonAlias({"thumbnailUrl", "imageUrl", "thumbnail"})
    private String thumbnailUrl;

    private String thumbnailPublicId;

    @JsonProperty("promoVideoUrl")
    @JsonAlias({"videoUrl", "promoVideoUrl", "video"})
    private String promoVideoUrl;

    private String videoPublicId;

    @JsonProperty("serviceDescription")
    @JsonAlias({"description", "serviceDescription"})
    @Column(columnDefinition = "TEXT")
    private String serviceDescription;

    private Double price;

    private String duration;

    private String orderType;

    private String suggestion;

    private String visibility;

    private String badges;

    @JsonProperty("category")
    private String category;

    @JsonProperty("videoUrl")
    public String getVideoUrl() {
        return promoVideoUrl;
    }

    @JsonProperty("videoUrl")
    public void setVideoUrl(String videoUrl) {
        if (videoUrl != null && !videoUrl.isBlank()) {
            this.promoVideoUrl = videoUrl;
        }
    }

    @JsonProperty("imageUrl")
    public String getImageUrl() {
        return thumbnailUrl;
    }

    @JsonProperty("imageUrl")
    public void setImageUrl(String imageUrl) {
        if (imageUrl != null && !imageUrl.isBlank()) {
            this.thumbnailUrl = imageUrl;
        }
    }

    @PrePersist
    protected void prePersist() {
        if (serviceId == null) {
            serviceId = "SERVICE_" +
                    UUID.randomUUID()
                            .toString()
                            .replace("-", "")
                            .substring(0, 12)
                            .toUpperCase();
        }
    }
}
