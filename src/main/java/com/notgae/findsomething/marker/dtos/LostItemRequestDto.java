package com.notgae.findsomething.marker.dtos;

import com.notgae.findsomething.marker.enums.Category;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;

import java.time.LocalDate;
import java.util.List;

@Schema(description = "분실물/습득물 마커 등록 요청")
@Builder
public record LostItemRequestDto(
        @Schema(description = "물품명", example = "검은색 지갑")
        String name,
        @Schema(description = "상세 설명", example = "천안역 근처에서 검은색 반지갑을 잃어버렸습니다.")
        String description,
        @Schema(description = "카테고리", example = "지갑")
        Category category,
        @Schema(description = "분실/습득 날짜", example = "2026-07-10")
        LocalDate lostDate,
        @Schema(description = "주소", example = "충청남도 천안시 동남구 대흥동")
        String location,
        @Schema(description = "상세 위치", example = "천안역 1번 출구")
        String locationDetail,
        @Schema(description = "위도", example = "36.8100")
        Double latitude,
        @Schema(description = "경도", example = "127.1460")
        Double longitude,
        @Schema(description = "이미지 URL 목록")
        List<String> images
) {}
