package com.notgae.findsomething.marker.dtos;

import com.notgae.findsomething.marker.entity.UserMarker;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;

import java.util.Collections;
import java.util.List;

@Schema(description = "사용자 마커에 포함되는 물품 상세 정보")
@Builder
public record ItemInfoResponse(
        @Schema(description = "물품 ID", example = "1")
        String id,
        @Schema(description = "물품명", example = "검은색 지갑")
        String name,
        @Schema(description = "상세 설명", example = "천안역 근처에서 검은색 반지갑을 잃어버렸습니다.")
        String description,
        @Schema(description = "카테고리", example = "지갑")
        String category,
        @Schema(description = "이미지 URL 목록")
        List<String> images,
        @Schema(description = "분실/습득 날짜", example = "2026-07-10")
        String lostDate,
        @Schema(description = "상세 위치", example = "천안역 1번 출구")
        String location,
        @Schema(description = "작성자 ID", example = "1")
        Long userId,
        @Schema(description = "작성자 닉네임", example = "홍길동")
        String displayName
) {
    public ItemInfoResponse {
        images = images != null ? List.copyOf(images) : Collections.emptyList();
    }

    public static ItemInfoResponse fromEntity(UserMarker marker) {
        return ItemInfoResponse.builder()
                .id(marker.getId().toString())
                .name(marker.getName())
                .description(marker.getDescription())
                .category(marker.getCategory() != null ? marker.getCategory().getDescription() : null)
                .images(marker.getImages())
                .lostDate(marker.getLostDate() != null ? marker.getLostDate().toString() : null)
                .location(marker.getLostLocationDetail())
                .userId(marker.getUser() != null ? marker.getUser().getId() : null)
                .displayName(marker.getUser() != null ? marker.getUser().getDisplayName() : null)
                .build();
    }
}
