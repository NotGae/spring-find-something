package com.notgae.findsomething.marker.dtos;

import com.notgae.findsomething.marker.enums.Category;
import lombok.Getter;
import lombok.NoArgsConstructor;
import java.time.LocalDate;
import java.util.List;

@Getter
@NoArgsConstructor
public class LostItemRequestDto {
    private String name;           // "아이폰 15 Pro"
    private String description;    // "검은색 케이스..."
    private Category category;       // "핸드폰"
    private LocalDate lostDate;    // "2026-03-25"
    private String location;       // "서울 중구 명동"
    private String locationDetail;
    private Double latitude;       // 37.5665
    private Double longitude;      // 126.978
    private List<String> images;   // ["https://s3.../img1.jpg", "https://s3.../img2.jpg"]
}