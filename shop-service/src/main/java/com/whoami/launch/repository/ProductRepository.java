package com.whoami.launch.repository;

import com.whoami.launch.entity.Product;
import com.whoami.launch.enums.ProductVisibility;
import com.whoami.launch.enums.StockStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface ProductRepository
        extends JpaRepository<Product, Long> {

    @Query("SELECT p FROM Product p WHERE p.name = :productName")
    List<Product> findByProductName(@org.springframework.data.repository.query.Param("productName") String productName);

    @Query("SELECT p FROM Product p WHERE LOWER(p.name) LIKE LOWER(CONCAT('%', :productName, '%'))")
    List<Product> findByProductNameContaining(@org.springframework.data.repository.query.Param("productName") String productName);

    List<Product> findByName(String name);

    List<Product> findByNameContaining(String name);

    List<Product> findByBusinessId(String businessId);

    void deleteByBusinessId(String businessId);

    List<Product> findByBusinessIdIn(Collection<String> businessIds);

    List<Product> findByVisibility(ProductVisibility visibility);

    List<Product> findByBadges(String badges);

    List<Product> findByQuality(String quality);

    @Query("""
            SELECT p
            FROM Product p
            WHERE p.businessId IN
            (
                SELECT b.businessId
                FROM Business b
                WHERE b.latitude IS NOT NULL
                AND b.longitude IS NOT NULL
            )
            """)
    List<Product> findAllWithBusinessCoordinates();

    long countByBusinessId(String businessId);

    @Query("SELECT p FROM Product p WHERE p.stock = :stockStatus")
    List<Product> findByStockStatus(@org.springframework.data.repository.query.Param("stockStatus") StockStatus stockStatus);

    List<Product> findByStock(StockStatus stock);

    Page<Product> findByBusinessId(
            String businessId,
            Pageable pageable);

    Optional<Product> findByProductId(String productId);
}
