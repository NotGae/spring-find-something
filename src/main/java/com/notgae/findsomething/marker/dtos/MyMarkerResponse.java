package com.notgae.findsomething.marker.dtos;

import com.notgae.findsomething.marker.entity.UserMarker;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MyMarkerResponse {
    private String id;
    private String name;
    private String category;
    private String lostDate;
    private String location;
    private List<String> images;
    private String status;

    // 엔티티를 DTO로 변환하는 정적 팩토리 메서드
    public static MyMarkerResponse fromEntity(UserMarker marker) {
        return MyMarkerResponse.builder()
                .id(marker.getId().toString())
                .name(marker.getName())
                .category(marker.getCategory().getDescription()) // 혹은 name()
                .lostDate(marker.getLostDate().toString())
                .location(marker.getAddress()) // 전체 주소 또는 상세 주소
                .images(marker.getImages() != null ? new ArrayList<>(marker.getImages()) : new ArrayList<>())                // 🚨 주의: UserMarker 엔티티에 status 필드가 있다면 가져오고, 없다면 만들어야 합니다!
                .status(marker.getStatus() != null ? marker.getStatus().name() : "ACTIVE")
                .build();
    }
}