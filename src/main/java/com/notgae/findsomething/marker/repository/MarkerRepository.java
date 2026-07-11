package com.notgae.findsomething.marker.repository;

import com.notgae.findsomething.baseEntity.BaseMapEntity;
import com.notgae.findsomething.marker.dtos.MarkerSummaryProjection;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface MarkerRepository extends JpaRepository<BaseMapEntity, Long> {

    @Query(value = """
            SELECT
                b.id AS id,
                b.latitude AS latitude,
                b.longitude AS longitude,
                b.name AS name,
                p.tel AS tel,
                CAST(p.last_synced_at AS VARCHAR) AS lastSyncedAt,
                CASE
                    WHEN b.dtype = 'USER' THEN 'user'
                    WHEN b.dtype = 'POLICE' THEN 'police'
                    ELSE LOWER(b.dtype)
                END AS type,
                u.category AS category
            FROM base_map_entity b
            LEFT JOIN user_marker u
                ON u.id = b.id
            LEFT JOIN police_stations_marker p
                ON p.id = b.id
            WHERE b.location && ST_MakeEnvelope(
                :swLng,
                :swLat,
                :neLng,
                :neLat,
                4326
            )
            AND (
                b.dtype <> 'USER'
                OR (
                    u.is_deleted = false
                    AND u.status = 'ACTIVE'
                )
            )
            """, nativeQuery = true)
    List<MarkerSummaryProjection> findMarkerSummariesWithinBounds(
            @Param("swLat") double swLat,
            @Param("swLng") double swLng,
            @Param("neLat") double neLat,
            @Param("neLng") double neLng
    );
}