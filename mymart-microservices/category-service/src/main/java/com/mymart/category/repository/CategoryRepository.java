package com.mymart.category.repository;

import com.mymart.category.entity.Category;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CategoryRepository extends JpaRepository<Category, Long> {

    Optional<Category> findBySlug(String slug);

    boolean existsBySlug(String slug);

    List<Category> findByParentIsNullOrderBySortOrderAsc();

    List<Category> findByFeaturedTrueAndStatusOrderBySortOrderAsc(String status);

    @Query("SELECT c FROM Category c WHERE c.parent IS NULL AND "
            + "(:search IS NULL OR LOWER(c.name) LIKE LOWER(CONCAT('%', :search, '%'))) "
            + "AND (:status IS NULL OR c.status = :status) "
            + "ORDER BY c.sortOrder ASC")
    Page<Category> searchRootCategories(@Param("search") String search,
                                        @Param("status") String status,
                                        Pageable pageable);

    @Query("SELECT c FROM Category c WHERE "
            + "(:search IS NULL OR LOWER(c.name) LIKE LOWER(CONCAT('%', :search, '%'))) "
            + "AND (:status IS NULL OR c.status = :status) "
            + "ORDER BY c.sortOrder ASC, c.name ASC")
    Page<Category> searchCategories(@Param("search") String search,
                                    @Param("status") String status,
                                    Pageable pageable);

    @Query("SELECT c FROM Category c WHERE LOWER(c.name) = LOWER(:name)")
    Optional<Category> findByNameIgnoreCase(@Param("name") String name);

    long countByParent_Id(Long parentId);
}
