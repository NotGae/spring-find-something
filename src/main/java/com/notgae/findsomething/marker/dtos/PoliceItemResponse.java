package com.notgae.findsomething.marker.dtos;

import com.notgae.findsomething.marker.entity.PoliceLostItem;
import com.notgae.findsomething.marker.entity.PoliceStationMarker;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;

import java.util.Collections;
import java.util.List;

@Schema(description = "경찰서 보관 유실물 응답")
@Builder
public record PoliceItemResponse(
        @Schema(description = "경찰청 유실물 접수 ID", example = "F202607100000001")
        String id,
        @Schema(description = "물품명", example = "검은색 지갑")
        String name,
        @Schema(description = "상세 설명", example = "검은색 반지갑")
        String description,
        @Schema(description = "카테고리", example = "지갑")
        String category,
        @Schema(description = "이미지 URL 목록")
        List<String> images,
        @Schema(description = "습득일", example = "20260710")
        String lostDate,
        @Schema(description = "보관 장소", example = "천안동남경찰서")
        String location
) {
    public PoliceItemResponse {
        images = images != null ? List.copyOf(images) : Collections.emptyList();
    }

    public static PoliceItemResponse of(PoliceLostItem item, PoliceStationMarker policeStation) {
        return PoliceItemResponse.builder()
                .id(item.getAtcId())
                .name(item.getPrdtNm())
                .description(item.getFdSbjt())
                .category(item.getCategoryName())
                .images(item.getFdFilePathImg() != null && !item.getFdFilePathImg().isEmpty()
                        ? List.of(item.getFdFilePathImg())
                        : Collections.emptyList())
                .lostDate(item.getFdYmd())
                .location(policeStation.getName())
                .build();
    }
}
