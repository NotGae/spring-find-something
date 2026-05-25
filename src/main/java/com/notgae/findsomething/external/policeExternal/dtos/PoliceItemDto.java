package com.notgae.findsomething.external.policeExternal.dtos;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlElement;
import jakarta.xml.bind.annotation.XmlRootElement;
import lombok.Builder;

@Builder
@XmlAccessorType(XmlAccessType.FIELD)
@XmlRootElement(name = "item")
public record PoliceItemDto(
        @XmlElement(name = "atcId") String atcId,
        @XmlElement(name = "fdPrdtNm") String prdtNm,
        @XmlElement(name = "fdSbjt") String fdSbjt,
        @XmlElement(name = "depPlace") String depPlace,
        @XmlElement(name = "prdtClNm") String categoryName,
        @XmlElement(name = "fdYmd") String fdYmd,
        @XmlElement(name = "fdFilePathImg") String fdFilePathImg,
        @XmlElement(name = "clrNm") String clrNm,
        @XmlElement(name = "fdLat") String fdLat,
        @XmlElement(name = "fdLnt") String fdLnt
) {
}