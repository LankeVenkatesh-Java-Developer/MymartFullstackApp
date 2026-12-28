package com.mymart.seller.repository;

import com.mymart.seller.entity.Seller;
import com.mymart.seller.entity.SellerStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface SellerRepository extends JpaRepository<Seller, Long> {

    Optional<Seller> findByUserId(Long userId);

    boolean existsByUserId(Long userId);

    boolean existsByStoreNameIgnoreCase(String storeName);

    List<Seller> findByStatus(SellerStatus status);

    Page<Seller> findByStatus(SellerStatus status, Pageable pageable);

    @Query("SELECT s FROM Seller s WHERE (:status IS NULL OR s.status = :status) " +
            "AND (:search IS NULL OR LOWER(s.storeName) LIKE LOWER(CONCAT('%', :search, '%')) " +
            "OR LOWER(s.contactEmail) LIKE LOWER(CONCAT('%', :search, '%')))")
    Page<Seller> search(@Param("status") SellerStatus status,
                        @Param("search") String search,
                        Pageable pageable);
}
