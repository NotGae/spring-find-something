package com.notgae.findsomething.marker.dtos;

import com.notgae.findsomething.marker.entity.UserMarker;
import lombok.Builder;

import java.util.Collections;
import java.util.List;

@Builder
public record ItemInfoResponse(
        String id,
        String name,
        String description,
        String category,
        List<String> images,
        String lostDate,
        String location,
        Long userId,
        String displayName
) {
    public ItemInfoResponse {
        images = images != null ? List.copyOf(images) : Collections.emptyList();
    }

    public static ItemInfoResponse fromEntity(UserMarker marker) {
        return ItemInfoResponse.builder()
                .id(marker.getId().toString())
                .name(marker.getName())
                .description(marker.getDescription())
                .category(marker.getCategory() != null ? marker.getCategory().getDescription() : null)
                .images(marker.getImages())
                .lostDate(marker.getLostDate() != null ? marker.getLostDate().toString() : null)
                .location(marker.getLostLocationDetail())
                .userId(marker.getUser() != null ? marker.getUser().getId() : null)
                .displayName(marker.getUser() != null ? marker.getUser().getDisplayName() : null)
                .build();
    }
}