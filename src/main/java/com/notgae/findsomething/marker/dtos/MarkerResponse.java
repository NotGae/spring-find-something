package com.notgae.findsomething.marker.dtos;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.notgae.findsomething.baseEntity.BaseMapEntity;
import com.notgae.findsomething.marker.entity.PoliceStationMarker;
import com.notgae.findsomething.marker.entity.UserMarker;
import lombok.Builder;

@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public record MarkerResponse(
        String id,
        Position position,
        String name,
        String tel,
        String lastSyncedAt,
        String type,
        String category,
        ItemInfoResponse itemInfo
) {
    public static MarkerResponse fromEntity(BaseMapEntity entity) {
        MarkerResponseBuilder builder = MarkerResponse.builder()
                .id(entity.getId().toString())
                .name(entity.getName())
                .position(new Position(entity.getLatitude(), entity.getLongitude()));

        if (entity instanceof UserMarker userMarker) {
            builder.type("user")
                    .category(userMarker.getCategory() != null ? userMarker.getCategory().getDescription() : null)
                    .itemInfo(ItemInfoResponse.fromEntity(userMarker));
        } else if (entity instanceof PoliceStationMarker policeMarker) {
            builder.type("police")
                    .tel(policeMarker.getTel())
                    .lastSyncedAt(policeMarker.getLastSyncedAt() != null ? policeMarker.getLastSyncedAt().toString() : null);
        }
        return builder.build();
    }

    @Builder
    public record Position(double lat, double lng) {}
}