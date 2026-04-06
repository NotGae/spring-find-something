package com.notgae.findsomething.external.policeExternal.dtos;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class PoliceStationResponse {
    private Long id;
    private String name;
    private String type;
    private String address;
    private String tel;
    private double latitude;
    private double longitude;
    private Double distance; // 거리 (미터 단위)
}