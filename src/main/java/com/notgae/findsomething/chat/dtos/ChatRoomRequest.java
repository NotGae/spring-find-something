package com.notgae.findsomething.chat.dtos;

import lombok.Builder;


@Builder
public record ChatRoomRequest(
        Long markerId,
        Long userId
) {}