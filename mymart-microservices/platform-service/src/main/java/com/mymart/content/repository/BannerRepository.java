package com.mymart.content.repository;

import com.mymart.content.entity.Banner;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface BannerRepository extends JpaRepository<Banner, Long> {

    List<Banner> findByActiveTrueOrderByDisplayOrderAscIdAsc();

    List<Banner> findByActiveTrueAndStartDateIsNullAndEndDateIsNullOrderByDisplayOrderAscIdAsc();

    List<Banner> findByActiveTrueAndStartDateLessThanEqualAndEndDateGreaterThanEqualOrderByDisplayOrderAscIdAsc(
            LocalDateTime now, LocalDateTime now2);
}
