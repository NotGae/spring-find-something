package com.notgae.findsomething.marker.service;

import com.notgae.findsomething.baseEntity.BaseMapEntity;
import com.notgae.findsomething.dtos.SliceResponse;
import com.notgae.findsomething.marker.dtos.*;
import com.notgae.findsomething.marker.entity.PoliceLostItem;
import com.notgae.findsomething.marker.entity.PoliceStationMarker;
import com.notgae.findsomething.marker.entity.UserMarker;
import com.notgae.findsomething.marker.repository.MarkerRepository;
import com.notgae.findsomething.marker.repository.PoliceLostItemRepository;
import com.notgae.findsomething.marker.repository.PoliceStationMarkerRepository;
import com.notgae.findsomething.marker.repository.UserMarkerRepository;
import lombok.RequiredArgsConstructor;
import org.locationtech.jts.geom.*;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true) // 🌟 읽기 전용 최적화
public class MarkerQueryService {

    private final MarkerRepository markerRepository;
    private final UserMarkerRepository userMarkerRepository;
    private final PoliceStationMarkerRepository policeStationMarkerRepository;
    private final PoliceLostItemRepository policeLostItemRepository;

    public List<MarkerResponse> getMarkersWithinBounds(double swLat, double swLng, double neLat, double neLng) {
        GeometryFactory geometryFactory = new GeometryFactory(new PrecisionModel(), 4326);
        Coordinate[] coordinates = new Coordinate[]{
                new Coordinate(swLng, swLat),
                new Coordinate(neLng, swLat),
                new Coordinate(neLng, neLat),
                new Coordinate(swLng, neLat),
                new Coordinate(swLng, swLat)
        };
        Polygon boundingBox = geometryFactory.createPolygon(coordinates);

        List<BaseMapEntity> markers = markerRepository.findMarkersWithinAreaWithDetails(boundingBox);

        return markers.stream()
                .map(MarkerResponse::fromEntity)
                .collect(Collectors.toList());
    }

    @Cacheable(value = "policeItems", key = "#markerId + '-' + #page")
    public SliceResponse getPoliceItems(Long markerId, int page, int size) {
        BaseMapEntity entity = policeStationMarkerRepository.findById(markerId)
                .orElseThrow(() -> new IllegalArgumentException("해당 마커를 찾을 수 없습니다."));

        if (!(entity instanceof PoliceStationMarker policeStation)) {
            throw new IllegalArgumentException("해당 마커는 경찰서가 아닙니다.");
        }

        int pageNumber = Math.max(page - 1, 0);
        Pageable pageable = PageRequest.of(pageNumber, size, Sort.by("fdYmd").descending());

        Slice<PoliceLostItem> items = policeLostItemRepository.findByPoliceStationRawId(policeStation.getId(), pageable);

        List<PoliceItemResponse> responses = items.stream()
                .map(item -> PoliceItemResponse.builder()
                        .id(item.getAtcId())
                        .name(item.getPrdtNm())
                        .description(item.getFdSbjt())
                        .category(item.getCategoryName())
                        .images(item.getFdFilePathImg() != null && !item.getFdFilePathImg().isEmpty()
                                ? List.of(item.getFdFilePathImg())
                                : Collections.emptyList())
                        .lostDate(item.getFdYmd())
                        .location(policeStation.getName())
                        .build())
                .collect(Collectors.toList());

        return new SliceResponse<>(responses, items.hasNext());
    }

    @Cacheable(value = "myMarkers", key = "#memberId")
    public List<MyMarkerResponse> getUserMarkersById(Long memberId) {
        List<UserMarker> markers = userMarkerRepository.findByUserId(memberId);
        return markers.stream()
                .map(MyMarkerResponse::fromEntity)
                .collect(Collectors.toList());
    }
}