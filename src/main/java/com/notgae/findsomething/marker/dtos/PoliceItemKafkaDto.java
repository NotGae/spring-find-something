package com.notgae.findsomething.marker.dtos;

import lombok.*;

@Getter
@Builder
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class PoliceItemKafkaDto {
    private String atcId;
    private String prdtNm;
    private String fdSbjt;
    private String categoryName;
    private String fdFilePathImg;
    private String fdYmd;
    private String clrNm;
    private Long policeStationId;
}