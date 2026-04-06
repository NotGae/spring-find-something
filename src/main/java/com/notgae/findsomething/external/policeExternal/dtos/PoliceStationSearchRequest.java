package com.notgae.findsomething.external.policeExternal.dtos;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class PoliceStationSearchRequest {
    private int page = 0;
    private int size = 10;
    private double latitude;
    private double longitude;
    private String keyword; // 검색어 (관서명 또는 주소)

    private Integer radius;

    public double getSafeRadius() {
        if (radius == null || radius <= 0) {
            return 3000.0; // 기본값
        }
        if (radius < 500) {
            return 500.0; // 최소 제한
        }
        if (radius > 20000) {
            return 20000.0; // 최대 제한
        }
        return radius.doubleValue();
    }
}