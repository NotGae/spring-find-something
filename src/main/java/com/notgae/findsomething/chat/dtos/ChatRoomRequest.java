package com.notgae.findsomething.chat.dtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

//"itemId": "item_id",
//        "userId": "other_user_id"
@Getter
@Builder
@AllArgsConstructor
public class ChatRoomRequest {
    private Long markerId;
    private Long userId;
}
