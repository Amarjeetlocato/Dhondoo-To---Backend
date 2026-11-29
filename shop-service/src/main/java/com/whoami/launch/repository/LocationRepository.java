package com.whoami.launch.repository;

import com.whoami.launch.entity.Location;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface LocationRepository
        extends JpaRepository<Location, Long> {

    Optional<Location> findByLocationId(String locationId);

    @Query("SELECT l FROM Location l WHERE l.userId = :userId ORDER BY l.id DESC")
    List<Location> findByUserIdOrderByTimestampDesc(@Param("userId") String userId);

    @Query("SELECT l FROM Location l ORDER BY l.id DESC")
    List<Location> findByTimestampBetween(
            LocalDateTime startTime,
            LocalDateTime endTime);

    List<Location> findByLatitudeAndLongitude(
            Double latitude,
            Double longitude);

    boolean existsByUserId(String userId);
}
