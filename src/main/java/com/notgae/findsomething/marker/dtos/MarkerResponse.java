package com.notgae.findsomething.marker.dtos;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.notgae.findsomething.marker.enums.Category;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;

@Schema(description = "지도에 표시되는 경량 마커 응답")
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public record MarkerResponse(
        @Schema(description = "마커 ID", example = "1")
        String id,
        @Schema(description = "마커 좌표")
        Position position,
        @Schema(description = "마커 이름", example = "천안동남경찰서")
        String name,
        @Schema(description = "경찰서 전화번호", example = "041-000-0000")
        String tel,
        @Schema(description = "마지막 경찰청 데이터 동기화 시각", example = "2026-07-10T12:30:00")
        String lastSyncedAt,
        @Schema(description = "마커 타입", example = "police", allowableValues = {"user", "police"})
        String type,
        @Schema(description = "사용자 마커 카테고리", example = "지갑")
        String category
) {
    public static MarkerResponse fromProjection(MarkerSummaryProjection projection) {
        return MarkerResponse.builder()
                .id(String.valueOf(projection.getId()))
                .position(new Position(projection.getLatitude(), projection.getLongitude()))
                .name(projection.getName())
                .tel(projection.getTel())
                .lastSyncedAt(projection.getLastSyncedAt())
                .type(projection.getType())
                .category(toCategoryDescription(projection.getCategory()))
                .build();
    }

    private static String toCategoryDescription(String category) {
        if (category == null || category.isBlank()) {
            return null;
        }
        try {
            return Category.valueOf(category).getDescription();
        } catch (IllegalArgumentException ignored) {
            return category;
        }
    }

    @Schema(description = "지도 좌표")
    @Builder
    public record Position(
            @Schema(description = "위도", example = "36.8100")
            double lat,
            @Schema(description = "경도", example = "127.1460")
            double lng
    ) {}
}
