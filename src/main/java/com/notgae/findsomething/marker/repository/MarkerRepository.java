package com.notgae.findsomething.marker.repository;

import com.notgae.findsomething.baseEntity.BaseMapEntity;
import com.notgae.findsomething.marker.entity.PoliceStationMarker;
import org.locationtech.jts.geom.Polygon;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface MarkerRepository extends JpaRepository<BaseMapEntity, Long> {

    @Query("SELECT b FROM BaseMapEntity b " +
            "LEFT JOIN FETCH TREAT(b AS UserMarker).user " + // 🌟 UserMarker인 경우, 연관된 user를 함께 조회 (N+1 해결)
            "WHERE within(b.location, :area) = true " +
            "AND (TYPE(b) <> UserMarker OR (TREAT(b AS UserMarker).isDeleted = false AND TREAT(b AS UserMarker).status = 'ACTIVE'))")
    List<BaseMapEntity> findMarkersWithinAreaWithDetails(@Param("area") Polygon area);
}