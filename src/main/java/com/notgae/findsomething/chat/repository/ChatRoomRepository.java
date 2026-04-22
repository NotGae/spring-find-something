package com.notgae.findsomething.chat.repository;

import com.notgae.findsomething.chat.dtos.ChatRoomResponse;
import com.notgae.findsomething.chat.entity.ChatRoom;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;


//private Long id;
//private String markerName;
//private String markerImage;
//private String otherUserName;
//private String lastMessage;
//private LocalDateTime lastMessageTime;
//private Long unreadCount;

public interface ChatRoomRepository extends JpaRepository<ChatRoom, String> {
    @Query("SELECT cr FROM ChatRoom cr " +
            "JOIN FETCH cr.marker m " +
            "JOIN FETCH cr.owner " +
            "JOIN FETCH cr.inquirer " +
            "WHERE cr.owner.id = :userId OR cr.inquirer.id = :userId " +
            "ORDER BY cr.lastMessageTime DESC")
    List<ChatRoom> findChatRoomsByUserId(@Param("userId") Long userId);

    Optional<ChatRoom> findByMarkerIdAndInquirerId(Long markerId, Long inquirerId);

    @Query("SELECT c FROM ChatRoom c " +
            "JOIN FETCH c.marker m " +
            "JOIN FETCH c.owner " +
            "JOIN FETCH c.inquirer " +
            "WHERE c.id = :chatRoomId")
    Optional<ChatRoom> findChatRoomDetailById(@Param("chatRoomId") String chatRoomId);

    @Query("SELECT COUNT(c) > 0 FROM ChatRoom c WHERE c.id = :roomId AND (c.owner.id = :userId OR c.inquirer.id = :userId)")
    boolean isParticipant(@Param("roomId") String roomId, @Param("userId") Long userId);
}
