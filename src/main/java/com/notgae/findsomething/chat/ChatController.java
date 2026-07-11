package com.notgae.findsomething.chat;

import com.notgae.findsomething.chat.dtos.*;
import com.notgae.findsomething.chat.service.ChatCommandService;
import com.notgae.findsomething.chat.service.ChatQueryService;
import com.notgae.findsomething.common.redis.RateLimiterService;
import com.notgae.findsomething.dtos.SliceResponse;
import com.notgae.findsomething.member.dtos.MemberDetails;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@Tag(name = "Chats", description = "분실물 작성자와 문의자 간 채팅방 및 메시지 API")
@SecurityRequirement(name = "JWT")
@RestController
@RequestMapping("/api/chats")
@RequiredArgsConstructor
public class ChatController {
    private final ChatCommandService chatCommandService;
    private final ChatQueryService chatQueryService;
    private final RateLimiterService rateLimiterService;

    @Schema(description = "채팅방 생성 응답")
    public record ChatRoomIdResponse(
            @Schema(description = "생성되거나 기존에 존재하는 채팅방 ID", example = "664f0f0a1a2b3c4d5e6f7890")
            String chatRoomId
    ) {}

    @Operation(summary = "채팅방 생성", description = "마커 ID와 상대 사용자 ID를 기반으로 채팅방을 생성하거나 기존 채팅방 ID를 반환합니다.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "채팅방 생성 또는 조회 성공",
                    content = @Content(schema = @Schema(implementation = ChatRoomIdResponse.class))),
            @ApiResponse(responseCode = "401", description = "인증 필요", content = @Content)
    })
    @PostMapping
    public ResponseEntity<ChatRoomIdResponse> createChatRoom(
            @RequestBody ChatRoomRequest request,
            @Parameter(hidden = true) @AuthenticationPrincipal MemberDetails member) {
        return ResponseEntity.ok(new ChatRoomIdResponse(chatCommandService.createChatRoom(request, member.getId())));
    }

    @Operation(summary = "채팅방 상세 조회", description = "채팅방 정보와 최근 메시지 목록을 조회합니다.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "채팅방 상세 조회 성공",
                    content = @Content(schema = @Schema(implementation = ChatDetailResponse.class))),
            @ApiResponse(responseCode = "403", description = "채팅방 접근 권한 없음", content = @Content),
            @ApiResponse(responseCode = "404", description = "채팅방을 찾을 수 없음", content = @Content)
    })
    @GetMapping("/{chatRoomId}")
    public ResponseEntity<ChatDetailResponse> getChatDetail(
            @Parameter(description = "채팅방 ID", example = "664f0f0a1a2b3c4d5e6f7890") @PathVariable String chatRoomId,
            @Parameter(hidden = true) @AuthenticationPrincipal MemberDetails member) {
        return ResponseEntity.ok(chatQueryService.getChatDetail(chatRoomId, member.getId()));
    }

    @Operation(summary = "이전 메시지 조회", description = "커서 시간 이전의 메시지를 Slice 형태로 조회합니다.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "이전 메시지 조회 성공",
                    content = @Content(schema = @Schema(implementation = SliceResponse.class))),
            @ApiResponse(responseCode = "404", description = "채팅방을 찾을 수 없음", content = @Content)
    })
    @GetMapping("/{chatRoomId}/messages")
    public ResponseEntity<SliceResponse<ChatDetailResponse.MessageResponse>> getPastMessages(
            @Parameter(description = "채팅방 ID", example = "664f0f0a1a2b3c4d5e6f7890") @PathVariable String chatRoomId,
            @Parameter(description = "조회 기준 커서 시간", example = "2026-07-10T12:30:00")
            @RequestParam("cursor") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime cursor) {

        SliceResponse<ChatDetailResponse.MessageResponse> pastMessages = chatQueryService.getPastMessages(chatRoomId, cursor);
        return ResponseEntity.ok(pastMessages);
    }

    @Operation(summary = "내 채팅방 목록 조회", description = "로그인한 사용자가 참여 중인 채팅방 목록을 최근 메시지 기준으로 조회합니다.")
    @ApiResponse(responseCode = "200", description = "내 채팅방 목록 조회 성공",
            content = @Content(schema = @Schema(implementation = ChatRoomResponse.class)))
    @GetMapping
    public ResponseEntity<List<ChatRoomResponse>> getMyChatRooms(
            @Parameter(hidden = true) @AuthenticationPrincipal MemberDetails member) {
        return ResponseEntity.ok(chatQueryService.getMyChatRooms(member.getId()));
    }

    @Operation(summary = "채팅 메시지 전송", description = "채팅방에 텍스트 또는 이미지 메시지를 전송합니다. Redis 기반 rate limit이 적용됩니다.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "메시지 전송 성공",
                    content = @Content(schema = @Schema(implementation = ChatMessageResponse.class))),
            @ApiResponse(responseCode = "429", description = "메시지 전송 요청 제한 초과", content = @Content)
    })
    @PostMapping("/chat/messages")
    public ResponseEntity<ChatMessageResponse> sendMessage(
            @RequestBody ChatMessageRequest request,
            @Parameter(hidden = true) @AuthenticationPrincipal MemberDetails member) {

        rateLimiterService.checkAllowed(RateLimiterService.Policy.CHAT_SEND, member.getId().toString());

        return ResponseEntity.ok(chatCommandService.sendMessage(member.getId(), member.getDisplayName(), request));
    }

}
