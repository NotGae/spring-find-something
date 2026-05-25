package com.notgae.findsomething.marker.dtos;

import com.notgae.findsomething.marker.entity.PoliceLostItem;
import com.notgae.findsomething.marker.entity.PoliceStationMarker;
import lombok.Builder;

import java.util.Collections;
import java.util.List;

@Builder
public record PoliceItemResponse(
        String id,
        String name,
        String description,
        String category,
        List<String> images,
        String lostDate,
        String location
) {
    public PoliceItemResponse {
        images = images != null ? List.copyOf(images) : Collections.emptyList();
    }

    public static PoliceItemResponse of(PoliceLostItem item, PoliceStationMarker policeStation) {
        return PoliceItemResponse.builder()
                .id(item.getAtcId())
                .name(item.getPrdtNm())
                .description(item.getFdSbjt())
                .category(item.getCategoryName())
                .images(item.getFdFilePathImg() != null && !item.getFdFilePathImg().isEmpty()
                        ? List.of(item.getFdFilePathImg())
                        : Collections.emptyList())
                .lostDate(item.getFdYmd())
                .location(policeStation.getName())
                .build();
    }
}