package com.notgae.findsomething.marker.dtos;

import com.notgae.findsomething.marker.entity.UserMarker;
import lombok.Builder;

import java.util.Collections;
import java.util.List;

@Builder
public record MyMarkerResponse(
        String id,
        String name,
        String category,
        String lostDate,
        String location,
        List<String> images,
        String status
) {
    public MyMarkerResponse {
        images = images != null ? List.copyOf(images) : Collections.emptyList();
    }

    public static MyMarkerResponse fromEntity(UserMarker marker) {
        return MyMarkerResponse.builder()
                .id(marker.getId().toString())
                .name(marker.getName())
                .category(marker.getCategory() != null ? marker.getCategory().getDescription() : null)
                .lostDate(marker.getLostDate() != null ? marker.getLostDate().toString() : null)
                .location(marker.getAddress())
                .images(marker.getImages())
                .status(marker.getStatus() != null ? marker.getStatus().name() : "ACTIVE")
                .build();
    }
}