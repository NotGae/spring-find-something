package com.notgae.findsomething.chat.dtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

//"content": "메시지 내용",
//        "imageUrl": "image_url (옵션)"
@Getter
@Builder
@AllArgsConstructor
public class ChatMessageRequest {
    private String chatRoomId;
    private String content;
    private String imageUrl;
}
