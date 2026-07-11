package com.notgae.findsomething.external.policeExternal.dtos;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "경찰서 검색 요청")
public record PoliceStationSearchRequest(
        @Schema(description = "페이지 번호", example = "0")
        Integer page,
        @Schema(description = "페이지 크기", example = "10")
        Integer size,
        @Schema(description = "기준 위도", example = "36.8100")
        double latitude,
        @Schema(description = "기준 경도", example = "127.1460")
        double longitude,
        @Schema(description = "검색 키워드", example = "천안")
        String keyword,
        @Schema(description = "검색 반경(m)", example = "3000")
        Integer radius
) {
    public PoliceStationSearchRequest {
        page = (page != null) ? page : 0;
        size = (size != null) ? size : 10;
    }

    public double getSafeRadius() {
        if (radius == null || radius <= 0) return 3000.0;
        if (radius < 500) return 500.0;
        if (radius > 20000) return 20000.0;
        return radius.doubleValue();
    }
}
