package com.notgae.findsomething.baseEntity.repositories;

import com.notgae.findsomething.baseEntity.BaseMapEntity;
import org.locationtech.jts.geom.Polygon;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface BaseMapEntityRepository extends JpaRepository<BaseMapEntity, Long> {

    // ✅ BaseMapEntity를 대상으로 쿼리하면 JPA가 알아서 JOIN하여 UserMarker, PoliceStationMarker를 모두 가져옵니다.
    @Query("SELECT m FROM BaseMapEntity m WHERE within(m.location, :area) = true")
    List<BaseMapEntity> findMarkersWithinScreen(@Param("area") Polygon area);
}