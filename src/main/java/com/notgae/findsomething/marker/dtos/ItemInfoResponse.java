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

    public static ItemInfoResponse fromEntity(UserMarker marker) {
        return ItemInfoResponse.builder()
                .id("item_" + marker.getId())
                .name(marker.getName())
                .description(marker.getDescription())
                .category(marker.getCategory().getDescription())
                .images(marker.getImages())
                .lostDate(marker.getLostDate().toString())
                .location(marker.getLostLocationDetail())
                .build();
    }
}