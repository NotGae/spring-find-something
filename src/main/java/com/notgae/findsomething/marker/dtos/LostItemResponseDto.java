package com.notgae.findsomething.marker.dtos;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;

@Schema(description = "분실물/습득물 마커 등록 응답")
@Builder
public record LostItemResponseDto(
        @Schema(description = "등록된 마커 ID", example = "1")
        Long id,
        @Schema(description = "작성자 ID", example = "1")
        Long userId
) {
    public static LostItemResponseDto of(Long id, Long userId) {
        return LostItemResponseDto.builder()
                .id(id)
                .userId(userId)
                .build();
    }

}
