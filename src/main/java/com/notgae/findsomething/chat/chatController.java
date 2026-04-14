package com.notgae.findsomething.chat;

import com.notgae.findsomething.chat.dtos.*;
import com.notgae.findsomething.chat.service.ChatCommandService;
import com.notgae.findsomething.chat.service.ChatQueryService;
import com.notgae.findsomething.member.dtos.MemberDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/chats")
@RequiredArgsConstructor
public class chatController {
    private final ChatCommandService chatCommandService;
    private final ChatQueryService chatQueryService;

    @PostMapping
    public ResponseEntity<String> createChatRoom(@RequestBody ChatRoomRequest request, @AuthenticationPrincipal MemberDetails member) {
        return ResponseEntity.ok(chatCommandService.createChatRoom(request, member.getId()));
    }

    @GetMapping("/{chatRoomId}")
    public ResponseEntity<ChatDetailResponse> getChatDetail(@PathVariable String chatRoomId,
                                                            @AuthenticationPrincipal MemberDetails member) {
        return ResponseEntity.ok(chatQueryService.getChatDetail(chatRoomId, member.getId()));
    }

    @GetMapping
    public ResponseEntity<List<ChatRoomResponse>> getMyChatRooms(@AuthenticationPrincipal MemberDetails member) {
        return ResponseEntity.ok(chatQueryService.getMyChatRooms(member.getId()));
    }

    @PostMapping("/{chatRoomId}/messages")
    public ResponseEntity<ChatMessageResponse> sendMessage(
            @PathVariable String chatRoomId,
            @RequestBody ChatMessageRequest request,
            @AuthenticationPrincipal MemberDetails member) {
        // Long roomId, Long senderId, String content, String imageUrl
        return ResponseEntity.ok(chatCommandService.sendMessage(chatRoomId, member.getId(), request));
    }

    @PatchMapping("/{chatRoomId}/read")
    public ResponseEntity<Void> markAsRead(
            @PathVariable String chatRoomId,
            @AuthenticationPrincipal MemberDetails member) {

        chatCommandService.resetUnreadCount(chatRoomId, member.getId());
        return ResponseEntity.ok().build();
    }

}
