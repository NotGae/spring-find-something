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
    @Query("SELECT c FROM ChatRoom c " +
            "JOIN FETCH c.marker " +
            "JOIN FETCH c.owner " +
            "JOIN FETCH c.inquirer " +
            "WHERE c.owner.id = :userId OR c.inquirer.id = :userId " +
            "ORDER BY c.lastMessageTime DESC NULLS LAST")
    List<ChatRoom> findMyChatRooms(@Param("userId") Long userId);

    Optional<ChatRoom> findByMarkerIdAndInquirerId(Long markerId, Long inquirerId);
}
