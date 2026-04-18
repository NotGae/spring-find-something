package com.notgae.findsomething.marker.dtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.Collections;
import java.util.List;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PoliceItemResponse {
    private String id;
    private String name;
    private String description;
    private String category;
    private List<String> images;
    private String lostDate;
    private String location;
}