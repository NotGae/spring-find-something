package com.notgae.findsomething.external.policeExternal.dtos;

import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlProperty;
import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlRootElement;
import lombok.Builder;

@Builder
@JacksonXmlRootElement(localName = "item")
public record PoliceItemDto(
        @JacksonXmlProperty(localName = "atcId") String atcId,
        @JacksonXmlProperty(localName = "fdPrdtNm") String prdtNm,
        @JacksonXmlProperty(localName = "fdSbjt") String fdSbjt,
        @JacksonXmlProperty(localName = "depPlace") String depPlace,
        @JacksonXmlProperty(localName = "prdtClNm") String categoryName,
        @JacksonXmlProperty(localName = "fdYmd") String fdYmd,
        @JacksonXmlProperty(localName = "fdFilePathImg") String fdFilePathImg,
        @JacksonXmlProperty(localName = "clrNm") String clrNm,
        @JacksonXmlProperty(localName = "fdLat") String fdLat,
        @JacksonXmlProperty(localName = "fdLnt") String fdLnt
) {
}
