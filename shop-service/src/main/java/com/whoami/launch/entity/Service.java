package com.whoami.launch.entity;

import java.util.UUID;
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

    @Column(unique = true, nullable = false, updatable = false, length = 30)
    private String serviceId;

    @Column(nullable = false, length = 30)
    private String businessId;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String thumbnailUrl;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String videoUrl;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String description;

    @Column(nullable = false)
    private Double price;

    @Column(nullable = false)
    private String duration;

    @Column(nullable = false)
    private String orderType;

    @Column(nullable = false)
    private String suggestion;

    @Column(nullable = false)
    private String visibility;

    @Column(nullable = false)
    private String badges;

    @Column(nullable = false)
    private String category;

    @PrePersist
    protected void prePersist() {
        if (serviceId == null) {
            serviceId = "SERVICE_" + UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase();
        }
    }
}
