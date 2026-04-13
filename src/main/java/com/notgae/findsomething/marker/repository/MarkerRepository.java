package com.notgae.findsomething.marker.repository;

import com.notgae.findsomething.baseEntity.BaseMapEntity;
import com.notgae.findsomething.marker.entity.PoliceStationMarker;
import org.locationtech.jts.geom.Polygon;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface MarkerRepository extends JpaRepository<BaseMapEntity, Long> {

    @Query("SELECT b FROM BaseMapEntity b WHERE within(b.location, :area) = true " +
            "AND (TYPE(b) <> UserMarker OR TREAT(b AS UserMarker).isDeleted = false)")
    List<BaseMapEntity> findMarkersWithinArea(@Param("area") Polygon area);
}