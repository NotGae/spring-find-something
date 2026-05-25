package com.notgae.findsomething.marker.dtos;

import com.notgae.findsomething.marker.enums.Category;
import lombok.Builder;

import java.time.LocalDate;
import java.util.List;

@Builder
public record LostItemRequestDto(
        String name,
        String description,
        Category category,
        LocalDate lostDate,
        String location,
        String locationDetail,
        Double latitude,
        Double longitude,
        List<String> images
) {}