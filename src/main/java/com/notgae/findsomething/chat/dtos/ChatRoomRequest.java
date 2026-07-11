package com.notgae.findsomething.chat.dtos;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;

@Schema(description = "채팅방 생성 요청")
@Builder
public record ChatRoomRequest(
        @Schema(description = "마커 ID", example = "1")
        Long markerId,
        @Schema(description = "상대 사용자 ID", example = "2")
        Long userId
) {}
