package com.notgae.findsomething.marker.repository;

import com.notgae.findsomething.marker.entity.PoliceLostItem;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Set;

public interface PoliceLostItemRepository extends JpaRepository<PoliceLostItem, String> {
    Slice<PoliceLostItem> findByPoliceStationRawId(Long policeStationId, Pageable pageable);

    @Modifying
    @Query("DELETE FROM PoliceLostItem p WHERE p.fdYmd < :thresholdDate")
    void deleteOldItems(@Param("thresholdDate") String thresholdDate);

    boolean existsByAtcId(String actId);

    @Query("SELECT p.atcId FROM PoliceLostItem p WHERE p.atcId IN :ids")
    Set<String> findExistingIdsIn(@Param("ids") List<String> ids);

    @Modifying
    void deleteByFdYmdBefore(String date);
}
