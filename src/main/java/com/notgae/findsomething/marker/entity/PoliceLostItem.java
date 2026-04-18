package com.notgae.findsomething.marker.entity;

import jakarta.persistence.*;
import jakarta.xml.bind.annotation.XmlElement;
import lombok.*;

@Entity
@Getter
@Builder
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
@Table(name = "police_lost_items")
public class PoliceLostItem {
    @Id
    @Column(name = "atc_id", length = 100)
    private String atcId; // 경찰청에서 발급하는 고유 관리번호(atcId)를 PK로 사용

    private String prdtNm;
    private String fdSbjt;
    private String depPlace;
    private String categoryName;
    private String fdYmd;
    private String fdFilePathImg;
    private String clrNm;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "police_station_id")
    private PoliceStationMarker policeStation;

    @Column(name = "police_station_id", insertable = false, updatable = false)
    private Long policeStationRawId;

}
