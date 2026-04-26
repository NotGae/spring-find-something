package com.notgae.findsomething.chat;

import com.notgae.findsomething.chat.dtos.*;
import com.notgae.findsomething.chat.entity.ChatMessage;
import com.notgae.findsomething.chat.entity.ChatRoom;
import com.notgae.findsomething.chat.repository.ChatMessageRepository;
import com.notgae.findsomething.chat.repository.ChatRoomRepository;
import com.notgae.findsomething.chat.service.ChatCommandService;
import com.notgae.findsomething.chat.service.ChatQueryService;
import com.notgae.findsomething.marker.repository.MarkerRepository;
import com.notgae.findsomething.marker.entity.UserMarker;
import com.notgae.findsomething.member.Member;
import com.notgae.findsomething.member.MemberRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class ChatServiceTest {

    @InjectMocks
    private ChatCommandService chatCommandService;
    @InjectMocks
    private ChatQueryService chatQueryService;

    @Mock
    private ChatRoomRepository chatRoomRepository;
    @Mock
    private ChatMessageRepository chatMessageRepository;
    @Mock
    private MarkerRepository markerRepository;
    @Mock
    private MemberRepository memberRepository;

    private Member owner;
    private Member inquirer;
    private UserMarker marker;
    private ChatRoom chatRoom;
    private String roomId;

    @BeforeEach
    void setUp() {
        roomId = UUID.randomUUID().toString();

        owner = Member.builder().displayName("물건주인").build();
        ReflectionTestUtils.setField(owner, "id", 1L);
        inquirer = Member.builder().displayName("발견자").build();
        ReflectionTestUtils.setField(inquirer, "id", 2L);

        marker = UserMarker.builder()
                .id(100L)
                .name("잃어버린 지갑")
                .images(List.of("image.jpg"))
                .build();

        chatRoom = ChatRoom.builder()
                .id(roomId)
                .marker(marker)
                .owner(owner)
                .inquirer(inquirer)
                .lastMessage("안녕하세요!")
                .lastMessageTime(LocalDateTime.now())
                .build();
    }

    @Test
    @DisplayName("채팅방 상세 조회 - 올바른 상대방 이름과 메시지 목록을 반환해야 한다")
    void getChatDetailTest() {
        // given
        ChatMessage message = ChatMessage.builder()
                .id(UUID.randomUUID().toString())
                .chatRoom(chatRoom)
                .sender(owner)
                .content("지갑 찾으셨나요?")
                .createdAt(LocalDateTime.now())
                .build();

        given(chatRoomRepository.findById(roomId)).willReturn(Optional.of(chatRoom));
        given(chatMessageRepository.findTop51ByChatRoomRawIdOrderByCreatedAtDesc(roomId)).willReturn(List.of(message));

        // when (문의자(id: 2L) 입장에서 조회 요청)
        ChatDetailResponse response = chatQueryService.getChatDetail(roomId, 2L);

        // then
        assertThat(response.getChatInfo().getMarkerName()).isEqualTo("잃어버린 지갑");
        // 문의자 입장에서 조회했으므로 상대방은 '물건주인'이어야 함
        assertThat(response.getChatInfo().getOtherUserName()).isEqualTo("물건주인");
        assertThat(response.getMessages()).hasSize(1);
        assertThat(response.getMessages().get(0).getContent()).isEqualTo("지갑 찾으셨나요?");
    }

    @Test
    @DisplayName("메시지 전송 - 메시지가 저장되고 채팅방의 마지막 메시지가 업데이트되어야 한다")
    void sendMessageTest() {
        // given
        ChatMessageRequest request = new ChatMessageRequest(roomId,"여기 있습니다!", null);

        ChatMessage savedMessage = ChatMessage.builder()
                .id(UUID.randomUUID().toString())
                .chatRoom(chatRoom)
                .sender(inquirer)
                .content("여기 있습니다!")
                .createdAt(LocalDateTime.now())
                .build();

        given(chatRoomRepository.findById(roomId)).willReturn(Optional.of(chatRoom));
        given(memberRepository.getReferenceById(2L)).willReturn(inquirer);
        given(chatMessageRepository.save(any(ChatMessage.class))).willReturn(savedMessage);

        // when
        ChatMessageResponse response = chatCommandService.sendMessage(2L, inquirer.getDisplayName(), request);

        // then
        verify(chatMessageRepository).save(any(ChatMessage.class));
        assertThat(response.getMessageId()).isEqualTo(savedMessage.getId());
        assertThat(chatRoom.getLastMessage()).isEqualTo("여기 있습니다!"); // 엔티티 업데이트 확인
        assertThat(chatRoom.getOwnerUnreadCount()).isEqualTo(1); // 주인의 안읽음 카운트가 1 증가했는지 확인
    }
}