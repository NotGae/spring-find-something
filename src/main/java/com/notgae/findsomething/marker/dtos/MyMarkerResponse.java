package com.notgae.findsomething.marker.dtos;

import com.notgae.findsomething.marker.entity.UserMarker;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;

import java.util.Collections;
import java.util.List;

@Schema(description = "내가 등록한 마커 응답")
@Builder
public record MyMarkerResponse(
        @Schema(description = "마커 ID", example = "1")
        String id,
        @Schema(description = "물품명", example = "검은색 지갑")
        String name,
        @Schema(description = "카테고리", example = "지갑")
        String category,
        @Schema(description = "분실/습득 날짜", example = "2026-07-10")
        String lostDate,
        @Schema(description = "주소", example = "충청남도 천안시 동남구 대흥동")
        String location,
        @Schema(description = "이미지 URL 목록")
        List<String> images,
        @Schema(description = "마커 상태", example = "ACTIVE")
        String status
) {
    public MyMarkerResponse {
        images = images != null ? List.copyOf(images) : Collections.emptyList();
    }

    public static MyMarkerResponse fromEntity(UserMarker marker) {
        return MyMarkerResponse.builder()
                .id(marker.getId().toString())
                .name(marker.getName())
                .category(marker.getCategory() != null ? marker.getCategory().getDescription() : null)
                .lostDate(marker.getLostDate() != null ? marker.getLostDate().toString() : null)
                .location(marker.getAddress())
                .images(marker.getImages())
                .status(marker.getStatus() != null ? marker.getStatus().name() : "ACTIVE")
                .build();
    }
}
