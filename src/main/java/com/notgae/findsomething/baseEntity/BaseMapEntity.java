package com.notgae.findsomething.baseEntity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;
import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.GeometryFactory;
import org.locationtech.jts.geom.Point;
import org.locationtech.jts.geom.PrecisionModel;

@Entity
@Getter
@SuperBuilder // ✅ 부모-자식 모두 SuperBuilder 통일
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Inheritance(strategy = InheritanceType.JOINED)
@DiscriminatorColumn(name = "dtype")
@Table(
        name = "base_map_entity",
        indexes = {
                @Index(name = "idx_map_location", columnList = "location"),
                @Index(name = "idx_map_created_at", columnList = "createdAt"),
                @Index(name = "idx_map_region", columnList = "sido, sigungu")
        }
)
public abstract class BaseMapEntity extends BaseTimeEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(columnDefinition = "TEXT", nullable = false)
    private String name;

    // 🚨 description, imageUrls 삭제 (UserMarker로 이동)

    @JsonIgnore
    @Column(columnDefinition = "geometry(Point, 4326)", nullable = false)
    private Point location;

    @Column(nullable = false)
    private Double latitude;
    @Column(nullable = false)
    private Double longitude;

    // 공통 주소 정보
    private String sido;
    private String sigungu;
    private String eupmyeondong;
    private String address;

    @PrePersist
    @PreUpdate
    public void syncLocation() {
        if (this.latitude != null && this.longitude != null) {
            this.location = createPoint(this.latitude, this.longitude);
        }
    }

    public void updateCoordinate(Double latitude, Double longitude) {
        this.latitude = latitude;
        this.longitude = longitude;
    }

    protected static Point createPoint(double lat, double lng) {
        GeometryFactory geometryFactory = new GeometryFactory(new PrecisionModel(), 4326);
        return geometryFactory.createPoint(new Coordinate(lng, lat));
    }
}