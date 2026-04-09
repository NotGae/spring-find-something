package com.notgae.findsomething.marker.dtos;

import com.notgae.findsomething.marker.entity.UserMarker;
import lombok.Builder;
import lombok.Getter;

import java.util.List;

@Getter
@Builder
public class ItemInfoResponse {
    private String id;
    private String name;
    private String description;
    private String category;
    private List<String> images;
    private String lostDate;
    private String location;

    private Long userId;     // 채팅방 생성 및 내 게시물 판별용
    private String displayName; // UI 표출용

    public static ItemInfoResponse fromEntity(UserMarker marker) {
        return ItemInfoResponse.builder()
                .id(marker.getId().toString())
                .name(marker.getName())
                .description(marker.getDescription())
                .category(marker.getCategory().getDescription())
                .images(marker.getImages())
                .lostDate(marker.getLostDate().toString())
                .location(marker.getLostLocationDetail())
                .userId(marker.getUser().getId())
                .displayName(marker.getUser().getDisplayName()) // 또는 getName()
                .build();
    }
}