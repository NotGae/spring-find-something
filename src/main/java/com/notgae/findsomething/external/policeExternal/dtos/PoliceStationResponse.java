package com.notgae.findsomething.external.policeExternal.dtos;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;

@Schema(description = "경찰서 검색 응답")
@Builder
public record PoliceStationResponse(
        @Schema(description = "경찰서 ID", example = "1")
        Long id,
        @Schema(description = "경찰서명", example = "천안동남경찰서")
        String name,
        @Schema(description = "기관 타입", example = "경찰서")
        String type,
        @Schema(description = "주소", example = "충청남도 천안시 동남구 청수6로 73")
        String address,
        @Schema(description = "전화번호", example = "041-590-2324")
        String tel,
        @Schema(description = "위도", example = "36.7850")
        double latitude,
        @Schema(description = "경도", example = "127.1590")
        double longitude,
        @Schema(description = "요청 좌표로부터 거리(m)", example = "1200.5")
        Double distance
) {
}
