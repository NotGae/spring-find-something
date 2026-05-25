package com.notgae.findsomething.marker.dtos;

import com.notgae.findsomething.external.policeExternal.dtos.PoliceItemDto;
import lombok.Builder;

@Builder
public record PoliceItemKafkaDto(
        String atcId,
        String prdtNm,
        String fdSbjt,
        String categoryName,
        String fdFilePathImg,
        String fdYmd,
        String clrNm,
        Long policeStationId
) {

    public static PoliceItemKafkaDto of(PoliceItemDto dto, Long policeStationId) {
        return PoliceItemKafkaDto.builder()
                .atcId(dto.atcId())
                .prdtNm(dto.prdtNm())
                .fdSbjt(dto.fdSbjt())
                .categoryName(dto.categoryName())
                .fdFilePathImg(dto.fdFilePathImg())
                .fdYmd(dto.fdYmd())
                .clrNm(dto.clrNm())
                .policeStationId(policeStationId)
                .build();
    }
}