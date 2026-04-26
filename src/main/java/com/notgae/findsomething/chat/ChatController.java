package com.notgae.findsomething.chat;

import com.notgae.findsomething.chat.dtos.*;
import com.notgae.findsomething.chat.service.ChatCommandService;
import com.notgae.findsomething.chat.service.ChatQueryService;
import com.notgae.findsomething.common.redis.RateLimiterService;
import com.notgae.findsomething.dtos.SliceResponse;
import com.notgae.findsomething.member.dtos.MemberDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/chats")
@RequiredArgsConstructor
public class ChatController {
    private final ChatCommandService chatCommandService;
    private final ChatQueryService chatQueryService;
    private final RateLimiterService rateLimiterService;

    public record ChatRoomIdResponse(String chatRoomId) {}

    @PostMapping
    public ResponseEntity<ChatRoomIdResponse> createChatRoom(@RequestBody ChatRoomRequest request, @AuthenticationPrincipal MemberDetails member) {
        return ResponseEntity.ok(new ChatRoomIdResponse(chatCommandService.createChatRoom(request, member.getId())));
    }

    @GetMapping("/{chatRoomId}")
    public ResponseEntity<ChatDetailResponse> getChatDetail(@PathVariable String chatRoomId,
                                                            @AuthenticationPrincipal MemberDetails member) {
        return ResponseEntity.ok(chatQueryService.getChatDetail(chatRoomId, member.getId()));
    }
    @GetMapping("/{chatRoomId}/messages")
    public ResponseEntity<SliceResponse<ChatDetailResponse.MessageResponse>> getPastMessages(
            @PathVariable String chatRoomId,
            @RequestParam("cursor") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime cursor) {

        SliceResponse<ChatDetailResponse.MessageResponse> pastMessages = chatQueryService.getPastMessages(chatRoomId, cursor);
        return ResponseEntity.ok(pastMessages);
    }

    @GetMapping
    public ResponseEntity<List<ChatRoomResponse>> getMyChatRooms(@AuthenticationPrincipal MemberDetails member) {
        return ResponseEntity.ok(chatQueryService.getMyChatRooms(member.getId()));
    }

    @PostMapping("/chat/messages")
    public ResponseEntity<ChatMessageResponse> sendMessage(
            @RequestBody ChatMessageRequest request,
            @AuthenticationPrincipal MemberDetails member) {

        rateLimiterService.checkAllowed(RateLimiterService.Policy.CHAT_SEND, member.getId().toString());

        // Long roomId, Long senderId, String content, String imageUrl
        return ResponseEntity.ok(chatCommandService.sendMessage(member.getId(), member.getDisplayName(), request));
    }

}
