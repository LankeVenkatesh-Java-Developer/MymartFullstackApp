package com.mymart.inventory.repository;

import com.mymart.inventory.entity.InventoryTransaction;
import com.mymart.inventory.entity.InventoryTransactionType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface InventoryTransactionRepository extends JpaRepository<InventoryTransaction, Long> {

    List<InventoryTransaction> findByProductIdOrderByCreatedAtDesc(Long productId);

    List<InventoryTransaction> findByOrderIdOrderByCreatedAtDesc(Long orderId);

    @Query("SELECT t FROM InventoryTransaction t WHERE "
            + "(:productId IS NULL OR t.productId = :productId) AND "
            + "(:orderId IS NULL OR t.orderId = :orderId) AND "
            + "(:type IS NULL OR t.type = :type) AND "
            + "(:search IS NULL OR t.productName LIKE %:search% OR t.sku LIKE %:search% "
            + "OR t.orderNumber LIKE %:search% OR t.reference LIKE %:search%)")
    Page<InventoryTransaction> search(@Param("productId") Long productId,
                                      @Param("orderId") Long orderId,
                                      @Param("type") InventoryTransactionType type,
                                      @Param("search") String search,
                                      Pageable pageable);
}
