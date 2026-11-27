package com.whoami.launch.entity;

import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonProperty;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "reels")
@Data
@AllArgsConstructor
@NoArgsConstructor
public class Reel {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(
            unique = true,
            nullable = false,
            updatable = false,
            length = 30
    )
    private String reelId;

    @JsonProperty("businessId")
    @JsonAlias({"shopId", "businessId"})
    @Column(nullable = false, length = 30)
    private String businessId;

    @JsonProperty("reelVideo")
    @JsonAlias({"videoUrl", "reelVideo", "video"})
    private String reelVideo;

    @JsonProperty("reelThumbnail")
    @JsonAlias({"thumbnailUrl", "reelThumbnail", "thumbnail", "imageUrl"})
    private String reelThumbnail;

    private String reelThumbnailPublicId;

    private String reelVideoPublicId;

    @JsonProperty("reelDescription")
    @JsonAlias({"description", "reelDescription", "caption", "title"})
    @Column(columnDefinition = "TEXT")
    private String reelDescription;

    @JsonProperty("videoUrl")
    public String getVideoUrl() {
        return reelVideo;
    }

    @JsonProperty("videoUrl")
    public void setVideoUrl(String videoUrl) {
        if (videoUrl != null && !videoUrl.isBlank()) {
            this.reelVideo = videoUrl;
        }
    }

    @JsonProperty("thumbnailUrl")
    public String getThumbnailUrl() {
        return reelThumbnail;
    }

    @JsonProperty("thumbnailUrl")
    public void setThumbnailUrl(String thumbnailUrl) {
        if (thumbnailUrl != null && !thumbnailUrl.isBlank()) {
            this.reelThumbnail = thumbnailUrl;
        }
    }

    @JsonProperty("title")
    public String getTitle() {
        return reelDescription;
    }

    @JsonProperty("title")
    public void setTitle(String title) {
        if (title != null && !title.isBlank() && (this.reelDescription == null || this.reelDescription.isBlank())) {
            this.reelDescription = title;
        }
    }

    @Column(columnDefinition = "TEXT")
    private String reelReviews;

    private Double reelRatings;

    @PrePersist
    protected void prePersist() {
        if (reelId == null) {
            reelId = "REEL_" +
                    UUID.randomUUID()
                            .toString()
                            .replace("-", "")
                            .substring(0, 12)
                            .toUpperCase();
        }
    }
}
