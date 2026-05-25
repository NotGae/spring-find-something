package com.notgae.findsomething.marker.entity;

import com.notgae.findsomething.external.policeExternal.dtos.PoliceItemDto;
import com.notgae.findsomething.marker.dtos.PoliceItemKafkaDto;
import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.domain.Persistable;

@Entity
@Getter
@Builder
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
@Table(name = "police_lost_items")
public class PoliceLostItem  implements Persistable<String> {
    @Id
    @Column(name = "atc_id", length = 100)
    private String atcId; // 경찰청에서 발급하는 고유 관리번호(atcId)를 PK로 사용

    private String prdtNm;
    private String fdSbjt;
    private String categoryName;
    private String fdYmd;
    private String fdFilePathImg;
    private String clrNm;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "police_station_id")
    private PoliceStationMarker policeStation;

    @Column(name = "police_station_id", insertable = false, updatable = false)
    private Long policeStationRawId;

    @Builder.Default
    @Transient // DB 컬럼으로 만들지 않음
    private boolean isNew = true; // 처음 객체가 생성될 때는 무조건 '새로운 객체'로 취급

    public static PoliceLostItem of(PoliceItemDto dto, PoliceStationMarker station) {
        return PoliceLostItem.builder()
                .atcId(dto.atcId())
                .prdtNm(dto.prdtNm())
                .fdSbjt(dto.fdSbjt())
                .categoryName(dto.categoryName())
                .fdFilePathImg(dto.fdFilePathImg())
                .fdYmd(dto.fdYmd())
                .clrNm(dto.clrNm())
                .policeStation(station)
                .build();
    }

    public static PoliceLostItem of(PoliceItemKafkaDto dto, PoliceStationMarker station) {
        return PoliceLostItem.builder()
                .atcId(dto.atcId())
                .prdtNm(dto.prdtNm())
                .fdSbjt(dto.fdSbjt())
                .categoryName(dto.categoryName())
                .fdFilePathImg(dto.fdFilePathImg())
                .fdYmd(dto.fdYmd())
                .clrNm(dto.clrNm())
                .policeStation(station)
                .build();
    }

    @Override
    public String getId() {
        return this.atcId;
    }

    @Override
    public boolean isNew() {
        return this.isNew; // JPA가 "이거 새 데이터야?" 물어볼 때 이 값을 반환
    }

    // DB에 INSERT 되기 직전, 또는 DB에서 SELECT로 데이터를 읽어온 직후에는
    // 더 이상 '새로운 객체'가 아니므로 false로 변경
    @PrePersist
    @PostLoad
    void markNotNew() {
        this.isNew = false;
    }
}
