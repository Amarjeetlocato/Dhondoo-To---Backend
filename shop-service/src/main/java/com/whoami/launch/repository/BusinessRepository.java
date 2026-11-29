package com.whoami.launch.repository;

import com.whoami.launch.entity.Business;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface BusinessRepository
        extends JpaRepository<Business, Long> {

    Optional<Business> findByBusinessName(String businessName);

    List<Business> findByUserId(String userId);

    List<Business> findByBusinessNameContaining(String businessName);

    boolean existsByUserId(String userId);

    @Query("""
            SELECT b
            FROM Business b
            WHERE b.latitude IS NOT NULL
            AND b.longitude IS NOT NULL
            AND NOT (b.latitude = 0.0 AND b.longitude = 0.0)
            AND b.businessStatus NOT IN (
                com.locato.enums.BusinessStatus.SUSPENDED,
                com.locato.enums.BusinessStatus.UNDER_REVIEW
            )
            """)
    List<Business> findAllWithCoordinates();

    @Query("""
            SELECT b
            FROM Business b
            WHERE b.latitude IS NOT NULL
            AND b.longitude IS NOT NULL
            AND NOT (b.latitude = 0.0 AND b.longitude = 0.0)
            AND b.businessStatus NOT IN (
                com.locato.enums.BusinessStatus.SUSPENDED,
                com.locato.enums.BusinessStatus.UNDER_REVIEW
            )
            AND b.latitude BETWEEN :minLat AND :maxLat
            AND b.longitude BETWEEN :minLng AND :maxLng
            """)
    List<Business> findWithinBoundingBox(
            @Param("minLat") Double minLat,
            @Param("maxLat") Double maxLat,
            @Param("minLng") Double minLng,
            @Param("maxLng") Double maxLng);

    Optional<Business> findByMobileNumber(String mobileNumber);

    List<Business> findByPincode(String pincode);

    List<Business> findByVillageContainingIgnoreCase(String village);

    List<Business> findByDistrictContainingIgnoreCase(String district);

    List<Business> findByStateContainingIgnoreCase(String state);

    Page<Business> findAll(Pageable pageable);

    Optional<Business> findBySlug(String slug);

    boolean existsBySlug(String slug);

	Optional<Business> findByBusinessId(String businessId);
}