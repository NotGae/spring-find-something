package com.notgae.findsomething.marker.dtos;

import lombok.Builder;

@Builder
public record LostItemResponseDto(
        Long id,
        Long userId
) {
    public static LostItemResponseDto of(Long id, Long userId) {
        return LostItemResponseDto.builder()
                .id(id)
                .userId(userId)
                .build();
    }

}