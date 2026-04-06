package com.notgae.findsomething.marker.dtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
@AllArgsConstructor
public class LostItemResponseDto {
    private Long id;
    private Long userId;
    // 필요하다면 등록 완료 메시지나 생성된 날짜 등을 추가로 반환
}