package com.whoami.launch.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import com.whoami.launch.entity.Service;

@Repository
public interface ServiceRepository
        extends JpaRepository<Service, Long> {

    Optional<Service> findByServiceId(String serviceId);

    @Query("SELECT s FROM Service s WHERE s.name = :serviceName")
    List<Service> findByServiceName(@org.springframework.data.repository.query.Param("serviceName") String serviceName);

    @Query("SELECT s FROM Service s WHERE LOWER(s.name) LIKE LOWER(CONCAT('%', :serviceName, '%'))")
    List<Service> findByServiceNameContaining(@org.springframework.data.repository.query.Param("serviceName") String serviceName);

    @Query("SELECT s FROM Service s WHERE s.name = :name")
    List<Service> findByName(@org.springframework.data.repository.query.Param("name") String name);

    @Query("SELECT s FROM Service s WHERE LOWER(s.name) LIKE LOWER(CONCAT('%', :name, '%'))")
    List<Service> findByNameContaining(@org.springframework.data.repository.query.Param("name") String name);

    List<Service> findByBusinessId(String businessId);

    void deleteByBusinessId(String businessId);

    List<Service> findByBusinessIdIn(Collection<String> businessIds);

    List<Service> findByVisibility(String visibility);

    List<Service> findByBadges(String badges);

    @Query("""
            SELECT s
            FROM Service s
            WHERE s.businessId IN
            (
                SELECT b.businessId
                FROM Business b
                WHERE b.latitude IS NOT NULL
                AND b.longitude IS NOT NULL
            )
            """)
    List<Service> findAllFromBusinessesWithCoordinates();

    long countByBusinessId(String businessId);

    Page<Service> findAll(Pageable pageable);

    Page<Service> findByBusinessId(
            String businessId,
            Pageable pageable);
}
