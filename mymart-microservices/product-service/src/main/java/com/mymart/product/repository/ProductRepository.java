package com.mymart.product.repository;

import com.mymart.product.entity.Product;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Repository
public interface ProductRepository extends JpaRepository<Product, Long> {

    Optional<Product> findBySlug(String slug);

    Optional<Product> findBySku(String sku);

    boolean existsBySku(String sku);

    boolean existsBySlug(String slug);

    @Query("SELECT p FROM Product p WHERE "
            + "(:status IS NULL OR p.status = :status) "
            + "AND (:categoryIds IS NULL OR p.categoryId IN :categoryIds) "
            + "AND (:brand IS NULL OR LOWER(p.brand) = LOWER(:brand)) "
            + "AND (:minPrice IS NULL OR p.price >= :minPrice) "
            + "AND (:maxPrice IS NULL OR p.price <= :maxPrice) "
            + "AND (:inStock IS NULL OR (:inStock = true AND p.stockQuantity > 0) OR (:inStock = false AND p.stockQuantity <= 0)) "
            + "AND (:minDiscount IS NULL OR (p.originalPrice IS NOT NULL AND p.originalPrice > p.price "
            + "AND (p.originalPrice - p.price) * 100 / p.originalPrice >= :minDiscount)) "
            + "AND (:search IS NULL OR LOWER(p.name) LIKE LOWER(CONCAT('%', :search, '%')) "
            + "OR LOWER(p.description) LIKE LOWER(CONCAT('%', :search, '%')) "
            + "OR LOWER(p.brand) LIKE LOWER(CONCAT('%', :search, '%')) "
            + "OR p.sku LIKE CONCAT('%', :search, '%'))")
    Page<Product> search(@Param("status") String status,
                         @Param("categoryIds") List<Long> categoryIds,
                         @Param("brand") String brand,
                         @Param("minPrice") BigDecimal minPrice,
                         @Param("maxPrice") BigDecimal maxPrice,
                         @Param("inStock") Boolean inStock,
                         @Param("minDiscount") Integer minDiscount,
                         @Param("search") String search,
                         Pageable pageable);

    @Query("SELECT p FROM Product p WHERE p.status = 'ACTIVE' AND p.featured = true ORDER BY p.createdAt DESC")
    List<Product> findFeatured(Pageable pageable);

    @Query("SELECT p FROM Product p WHERE p.status = 'ACTIVE' AND p.trending = true ORDER BY p.createdAt DESC")
    List<Product> findTrending(Pageable pageable);

    @Query("SELECT p FROM Product p WHERE p.status = 'ACTIVE' AND p.bestSeller = true ORDER BY p.createdAt DESC")
    List<Product> findBestSellers(Pageable pageable);

    @Query("SELECT p FROM Product p WHERE p.status = 'ACTIVE' AND p.latest = true ORDER BY p.createdAt DESC")
    List<Product> findLatest(Pageable pageable);

    @Query("SELECT p FROM Product p WHERE p.status = 'ACTIVE' AND p.originalPrice IS NOT NULL "
            + "AND p.originalPrice > p.price ORDER BY p.createdAt DESC")
    List<Product> findOffers(Pageable pageable);

    @Query("SELECT p FROM Product p WHERE p.status = 'ACTIVE' AND p.categoryId = :categoryId "
            + "ORDER BY p.createdAt DESC")
    Page<Product> findByCategory(@Param("categoryId") Long categoryId, Pageable pageable);

    @Query("SELECT DISTINCT p.brand FROM Product p WHERE p.status = 'ACTIVE' AND p.brand IS NOT NULL ORDER BY p.brand")
    List<String> findDistinctBrands();

    @Modifying
    @Query("UPDATE Product p SET p.stockQuantity = p.stockQuantity - :quantity WHERE p.id = :productId AND p.stockQuantity >= :quantity")
    int decrementStock(@Param("productId") Long productId, @Param("quantity") int quantity);

    @Modifying
    @Query("UPDATE Product p SET p.stockQuantity = p.stockQuantity + :quantity WHERE p.id = :productId")
    int incrementStock(@Param("productId") Long productId, @Param("quantity") int quantity);

    long countByCategoryId(Long categoryId);

    long countByStatus(String status);

    @Query("SELECT p FROM Product p WHERE p.status = 'ACTIVE' AND p.stockQuantity <= :threshold ORDER BY p.stockQuantity ASC")
    List<Product> findLowStock(@Param("threshold") int threshold, Pageable pageable);

    @Query("SELECT p.categoryId, COUNT(p) FROM Product p WHERE p.status = 'ACTIVE' GROUP BY p.categoryId")
    List<Object[]> countByCategoryIdGrouped();
}
