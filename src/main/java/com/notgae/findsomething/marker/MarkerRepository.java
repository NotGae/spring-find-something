package com.notgae.findsomething.marker;

import com.notgae.findsomething.baseEntity.BaseMapEntity;
import org.locationtech.jts.geom.Polygon;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

// 🌟 UserMarker가 아닌 BaseMapEntity를 대상으로 변경합니다.
public interface MarkerRepository extends JpaRepository<BaseMapEntity, Long> {

    // Hibernate Spatial의 within 함수 사용
    @Query("SELECT m FROM BaseMapEntity m WHERE within(m.location, :area) = true")
    List<BaseMapEntity> findMarkersWithinScreen(@Param("area") Polygon area);
}