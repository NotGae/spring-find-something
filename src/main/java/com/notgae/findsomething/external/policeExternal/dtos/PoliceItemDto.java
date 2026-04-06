package com.notgae.findsomething.external.policeExternal.dtos;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlElement;
import jakarta.xml.bind.annotation.XmlRootElement;
import lombok.*;

@Getter
@Setter
@ToString
@XmlAccessorType(XmlAccessType.FIELD)
@XmlRootElement(name = "item")
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PoliceItemDto {

    @XmlElement(name = "atcId") // 관리 ID (예: F2026012100004311)
    private String atcId;

    @XmlElement(name = "fdPrdtNm") // 물품명 (예: 검은색 파우치 지갑)
    private String prdtNm;

    @XmlElement(name = "fdSbjt") // 상세설명 (예: ...습득하여 보관하고 있습니다.)
    private String fdSbjt;

    @XmlElement(name = "depPlace") // 보관장소 (예: 사직파출소)
    private String depPlace;

    @XmlElement(name = "prdtClNm") // 물품분류 (예: 지갑 > 기타 지갑)
    private String categoryName;

    @XmlElement(name = "fdYmd") // 습득일자 (예: 2026-01-21)
    private String fdYmd;

    @XmlElement(name = "fdFilePathImg") // 이미지 경로
    private String fdFilePathImg;

    @XmlElement(name = "clrNm") // 색상명 (예: 블랙(검정))
    private String clrNm;

    // XML에 좌표 정보(fdLat, fdLnt)가 없으므로 null로 들어올 것입니다.
    // 서비스 로직에서 depPlace(보관장소)를 기반으로 좌표를 보정하는 로직이 필요할 수 있습니다.
    @XmlElement(name = "fdLat")
    private String fdLat;

    @XmlElement(name = "fdLnt")
    private String fdLnt;
}