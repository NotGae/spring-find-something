package com.notgae.findsomething.dtos;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@Schema(description = "무한 스크롤 Slice 응답")
public record SliceResponse<T>(
        @Schema(description = "현재 Slice의 데이터 목록")
        List<T> content,
        @Schema(description = "다음 Slice 존재 여부", example = "true")
        boolean hasNext
) {
}
