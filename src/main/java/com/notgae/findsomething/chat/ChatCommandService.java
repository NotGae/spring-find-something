package com.notgae.findsomething.chat;

import com.notgae.findsomething.chat.dtos.ChatMessageRequest;
import com.notgae.findsomething.chat.dtos.ChatMessageResponse;
import com.notgae.findsomething.chat.dtos.ChatRoomRequest;
import com.notgae.findsomething.chat.dtos.ChatDetailResponse;
import com.notgae.findsomething.chat.entity.ChatMessage;
import com.notgae.findsomething.chat.entity.ChatRoom;
import com.notgae.findsomething.chat.repository.ChatMessageRepository;
import com.notgae.findsomething.chat.repository.ChatRoomRepository;
import com.notgae.findsomething.marker.entity.UserMarker;
import com.notgae.findsomething.marker.repository.MarkerRepository;
import com.notgae.findsomething.member.Member;
import com.notgae.findsomething.member.MemberRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Transactional
public class ChatCommandService {

    private final ChatRoomRepository chatRoomRepository;
    private final ChatMessageRepository chatMessageRepository;
    private final MarkerRepository markerRepository;
    private final MemberRepository memberRepository;
    private final SimpMessagingTemplate messagingTemplate;

    public String createChatRoom(ChatRoomRequest request, Long currentUserId) {
        UserMarker targetMarker = (UserMarker) markerRepository.findById(request.getMarkerId())
                .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 분실물입니다."));

        if (!targetMarker.getUser().getId().equals(request.getUserId())) {
            throw new IllegalArgumentException("잘못된 요청입니다. (물건 주인 정보가 일치하지 않습니다.)");
        }
        if (currentUserId.equals(targetMarker.getUser().getId())) {
            throw new IllegalArgumentException("자신이 등록한 물건에는 채팅할 수 없습니다.");
        }

        Optional<ChatRoom> existingRoom = chatRoomRepository.findByMarkerIdAndInquirerId(request.getMarkerId(), currentUserId);
        if (existingRoom.isPresent()) {
            return existingRoom.get().getId();
        }

        Member ownerMember = targetMarker.getUser();
        Member inquirerMember = memberRepository.getReferenceById(currentUserId);

        ChatRoom newRoom = ChatRoom.builder()
                .marker(targetMarker)
                .owner(ownerMember)
                .inquirer(inquirerMember)
                .build();

        return chatRoomRepository.save(newRoom).getId();
    }

    public ChatMessageResponse sendMessage(String chatRoomId, Long senderId, ChatMessageRequest request) {
        ChatRoom room = chatRoomRepository.findById(chatRoomId)
                .orElseThrow(() -> new IllegalArgumentException("채팅방이 없습니다."));

        Member sender = memberRepository.getReferenceById(senderId);
        String content = request.getContent();
        String imageUrl = request.getImageUrl();

        ChatMessage message = ChatMessage.builder()
                .chatRoom(room)
                .sender(sender)
                .content(content)
                .imageUrl(imageUrl)
                .build();
        ChatMessage savedMessage = chatMessageRepository.save(message);

        String displayMessage = (content == null || content.isEmpty()) && imageUrl != null ? "(사진)" : content;
        room.updateLastMessage(displayMessage, LocalDateTime.now(), senderId);

        ChatDetailResponse.MessageResponse wsMessage = ChatDetailResponse.MessageResponse.builder()
                .id(message.getId())
                .senderId(sender.getId())
                .senderName(sender.getDisplayName())
                .content(message.getContent())
                .imageUrl(message.getImageUrl())
                .timestamp(message.getCreatedAt())
                .build();
        messagingTemplate.convertAndSend("/sub/chats/" + chatRoomId, wsMessage);

        return ChatMessageResponse.builder()
                .messageId(savedMessage.getId())
                .timestamp(savedMessage.getCreatedAt())
                .build();
    }

    public void resetUnreadCount(String chatRoomId, Long currentUserId) {
        ChatRoom room = chatRoomRepository.findById(chatRoomId)
                .orElseThrow(() -> new IllegalArgumentException("채팅방이 없습니다."));

        if (!room.getOwner().getId().equals(currentUserId) && !room.getInquirer().getId().equals(currentUserId)) {
            throw new IllegalArgumentException("해당 채팅방에 접근할 권한이 없습니다.");
        }
        room.resetUnreadCount(currentUserId);
    }
}