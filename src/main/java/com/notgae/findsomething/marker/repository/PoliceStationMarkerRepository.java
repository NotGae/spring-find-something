package com.notgae.findsomething.marker.repository;

import com.notgae.findsomething.marker.entity.PoliceStationMarker;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface PoliceStationMarkerRepository extends JpaRepository<PoliceStationMarker, Long> {
    boolean existsByName(String name);
    List<PoliceStationMarker> findByLatitude(Double latitude);

    @Query("SELECT p FROM PoliceStationMarker p")
    List<PoliceStationMarker> findAllPoliceStations();
}