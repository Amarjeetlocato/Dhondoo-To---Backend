package com.whoami.launch.entity;

import java.time.LocalDateTime;
import java.util.UUID;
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

    @Column(unique = true, nullable = false, updatable = false, length = 30)
    private String reelId;

    @Column(nullable = false, length = 30)
    private String businessId;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String reelVideo;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String reelThumbnail;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String reelDescription;

    @Column(nullable = false, length = 150)
    private String reelTitle;

    @Column(columnDefinition = "TEXT")
    private String reelReviews;

    @Column(nullable = false)
    private Double ratings = 0.0;

    @Column(nullable = false)
    private Long reelLikes = 0L;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void prePersist() {
        if (reelId == null) {
            reelId = "REEL_" + UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase();
        }
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }
}
