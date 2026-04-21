package com.notgae.findsomething.marker.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.notgae.findsomething.baseEntity.BaseMapEntity;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.SuperBuilder;
import org.locationtech.jts.geom.Point;

import java.time.LocalDateTime;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
@SuperBuilder
@DiscriminatorValue("POLICE")
@Table(name = "police_stations_marker")
public class PoliceStationMarker extends BaseMapEntity {

    private String type; // 지구대, 파출소, 경찰서

    private String tel; // 전화번호 (지구대 파일에만 있음, 경찰서는 null 가능)

    @Column(name = "last_synced_at")
    private LocalDateTime lastSyncedAt;

    public void updateSyncTime() {
        this.lastSyncedAt = LocalDateTime.now();
    }
}