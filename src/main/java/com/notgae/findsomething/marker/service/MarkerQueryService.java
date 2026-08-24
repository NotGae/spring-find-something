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
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MarkerQueryService {

    private final MarkerRepository markerRepository;
    private final UserMarkerRepository userMarkerRepository;
    private final PoliceStationMarkerRepository policeStationMarkerRepository;
    private final PoliceLostItemRepository policeLostItemRepository;

    public List<MarkerResponse> getMarkersWithinBounds(
            double swLat,
            double swLng,
            double neLat,
            double neLng
    ) {

        List<MarkerSummaryProjection> projections =
                markerRepository.findMarkerSummariesWithinBounds(
                        swLat,
                        swLng,
                        neLat,
                        neLng
                );

        List<MarkerResponse> responses = projections.stream()
                .map(MarkerResponse::fromProjection)
                .toList();
        return responses;
    }

    @Cacheable(value = "UserMarkers", key = "#markerId")
    public ItemInfoResponse getUserMarkerDetail(Long markerId) {
        UserMarker marker = userMarkerRepository.findActiveMarkerDetail(markerId)
                .orElseThrow(() -> new IllegalArgumentException("해당 사용자 마커를 찾을 수 없습니다."));

        return ItemInfoResponse.fromEntity(marker);
    }

    @Cacheable(value = "policeItems", key = "#markerId + '-' + #page + '-' + #size")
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
                .map(item -> PoliceItemResponse.of(item, policeStation))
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
