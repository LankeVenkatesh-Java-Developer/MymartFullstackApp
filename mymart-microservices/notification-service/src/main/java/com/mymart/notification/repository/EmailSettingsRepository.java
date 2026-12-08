package com.mymart.notification.repository;

import com.mymart.notification.entity.EmailSettings;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface EmailSettingsRepository extends JpaRepository<EmailSettings, Long> {

    Optional<EmailSettings> findFirstByOrderByIdAsc();
}
