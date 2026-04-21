package com.notgae.findsomething.marker.dtos;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.notgae.findsomething.baseEntity.BaseMapEntity;
import com.notgae.findsomething.marker.entity.PoliceStationMarker;
import com.notgae.findsomething.marker.entity.UserMarker;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL) // 🌟 null인 필드는 JSON 응답에서 아예 제외시킵니다. (경찰서 마커의 itemInfo 등)
public class MarkerResponse {
    private String id;
    private Position position;
    private String name;
    private String tel;
    private String lastSyncedAt;
    private String type; // "user" 또는 "police"
    private String category;
    private ItemInfoResponse itemInfo; // UserMarker 전용 필드

    @Getter
    @AllArgsConstructor
    public static class Position {
        private double lat;
        private double lng;
    }

    // 🌟 Entity 다형성을 활용하여 하나의 메서드에서 알맞은 DTO를 생성합니다.
    public static MarkerResponse fromEntity(BaseMapEntity entity) {
        MarkerResponseBuilder builder = MarkerResponse.builder()
                .id(entity.getId().toString())
                .name(entity.getName())
                .position(new Position(entity.getLatitude(), entity.getLongitude()));

        if (entity instanceof UserMarker userMarker) {
            // 유저 마커일 경우
            builder.type("user")
                    .category(userMarker.getCategory().getDescription())
                    .itemInfo(ItemInfoResponse.fromEntity(userMarker));
        } else if (entity instanceof PoliceStationMarker policeMarker) {
            // 경찰서 마커일 경우 (분실물 리스트는 지연 로딩을 위해 제외)
            builder.type("police")
                    .tel(policeMarker.getTel())
                    .lastSyncedAt(policeMarker.getLastSyncedAt() != null ?
                            policeMarker.getLastSyncedAt().toString() : null);
        }
        return builder.build();
    }
}