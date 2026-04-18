package com.notgae.findsomething.marker.repository;

import com.notgae.findsomething.marker.entity.PoliceLostItem;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PoliceLostItemRepository extends JpaRepository<PoliceLostItem, String> {
    Page<PoliceLostItem> findByPoliceStationRawId(Long policeStationId, Pageable pageable);

    @Modifying
    @Query("DELETE FROM PoliceLostItem p WHERE p.fdYmd < :thresholdDate")
    void deleteOldItems(@Param("thresholdDate") String thresholdDate);

    boolean existsByAtcId(String actId);
}
