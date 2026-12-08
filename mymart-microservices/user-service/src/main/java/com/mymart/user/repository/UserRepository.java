package com.mymart.user.repository;

import com.mymart.user.entity.Role;
import com.mymart.user.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);

    Optional<User> findByMobile(String mobile);

    boolean existsByEmail(String email);

    boolean existsByMobile(String mobile);

    java.util.List<User> findByRole(Role role);

    long countByRole(Role role);

    @Query("SELECT u FROM User u WHERE "
            + "(:search IS NULL OR LOWER(u.email) LIKE LOWER(CONCAT('%', :search, '%')) "
            + "OR LOWER(u.firstName) LIKE LOWER(CONCAT('%', :search, '%')) "
            + "OR LOWER(u.lastName) LIKE LOWER(CONCAT('%', :search, '%')) "
            + "OR u.mobile LIKE CONCAT('%', :search, '%')) "
            + "AND (:status IS NULL OR u.status = :status) "
            + "AND (:role IS NULL OR u.role = :role)")
    Page<User> search(@Param("search") String search,
                      @Param("status") com.mymart.user.entity.UserStatus status,
                      @Param("role") com.mymart.user.entity.Role role,
                      Pageable pageable);
}
