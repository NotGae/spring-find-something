package com.notgae.findsomething.marker.repository;

import com.notgae.findsomething.marker.entity.PoliceStationMarker;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PoliceStationMarkerRepository extends JpaRepository<PoliceStationMarker, Long> {
    boolean existsByName(String name);
    List<PoliceStationMarker> findByLatitude(Double latitude);
//    @Query(value = """
//    SELECT
//        p.id,
//        p.name,
//        p.type,
//        p.address,
//        p.tel,
//        p.latitude,
//        p.longitude,
//        ST_Distance(
//            p.location,
//            ST_MakePoint(:lng, :lat)::geography
//        ) AS distance
//    FROM police_stations p
//    WHERE
//        ST_DWithin(
//            p.location,
//            ST_MakePoint(:lng, :lat)::geography,
//            :radius
//        )
//        AND (
//            :keyword IS NULL
//            OR :keyword = ''
//            OR p.name ILIKE CONCAT('%', :keyword, '%')
//            OR p.address ILIKE CONCAT('%', :keyword, '%')
//        )
//    ORDER BY distance ASC
//    """,
//            countQuery = """
//    SELECT COUNT(*)
//    FROM police_stations p
//    WHERE
//        ST_DWithin(
//            p.location,
//            ST_MakePoint(:lng, :lat)::geography,
//            :radius
//        )
//        AND (
//            :keyword IS NULL
//            OR :keyword = ''
//            OR p.name ILIKE CONCAT('%', :keyword, '%')
//            OR p.address ILIKE CONCAT('%', :keyword, '%')
//        )
//    """,
//            nativeQuery = true)
//    Page<PoliceStationWithDistance> searchStationsWithDistance(
//            @Param("lat") double lat,
//            @Param("lng") double lng,
//            @Param("radius") double radius,
//            @Param("keyword") String keyword,
//            Pageable pageable
//    );
}