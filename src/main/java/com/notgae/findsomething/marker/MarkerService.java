package com.notgae.findsomething.marker;

import com.notgae.findsomething.baseEntity.BaseMapEntity;
import com.notgae.findsomething.external.policeExternal.dtos.PoliceItemDto;
import com.notgae.findsomething.external.policeExternal.services.PoliceStationQueryService;
import com.notgae.findsomething.kakaoExternal.KakaoGeoService;
import com.notgae.findsomething.marker.dtos.*;
import com.notgae.findsomething.marker.entity.PoliceLostItem;
import com.notgae.findsomething.marker.entity.PoliceStationMarker;

import com.notgae.findsomething.marker.entity.UserMarker;
import com.notgae.findsomething.marker.enums.UserMarkerStatus;
import com.notgae.findsomething.marker.repository.MarkerRepository;
import com.notgae.findsomething.marker.repository.PoliceLostItemRepository;
import com.notgae.findsomething.marker.repository.UserMarkerRepository;
import com.notgae.findsomething.member.Member;
import com.notgae.findsomething.member.MemberRepository;
import lombok.RequiredArgsConstructor;
import org.locationtech.jts.geom.*;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MarkerService {

    private final MarkerRepository markerRepository;
    private final UserMarkerRepository userMarkerRepository;
    private final MemberRepository memberRepository;
    private final PoliceLostItemRepository policeLostItemRepository;
    private final KakaoGeoService kakaoGeoService;
    private final PoliceStationQueryService policeStationQueryService;

    public List<MarkerResponse> getMarkersWithinBounds(double swLat, double swLng, double neLat, double neLng) {
        GeometryFactory geometryFactory = new GeometryFactory(new PrecisionModel(), 4326);
        Coordinate[] coordinates = new Coordinate[]{
                new Coordinate(swLng, swLat), // SW
                new Coordinate(neLng, swLat), // SE
                new Coordinate(neLng, neLat), // NE
                new Coordinate(swLng, neLat), // NW
                new Coordinate(swLng, swLat)  // 다시 SW로 닫아줌
        };
        Polygon boundingBox = geometryFactory.createPolygon(coordinates);

        List<BaseMapEntity> markers = markerRepository.findMarkersWithinArea(boundingBox);

        return markers.stream()
                .map(MarkerResponse::fromEntity)
                .collect(Collectors.toList());
    }

    @Cacheable(value = "policeItems", key = "#markerId + '-' + #page")
    public List<PoliceItemResponse> getPoliceItems(Long markerId, int page, int size) {

        BaseMapEntity entity = markerRepository.findById(markerId)
                .orElseThrow(() -> new IllegalArgumentException("해당 마커를 찾을 수 없습니다."));

        if (!(entity instanceof PoliceStationMarker policeStation)) {
            throw new IllegalArgumentException("해당 마커는 경찰서가 아닙니다.");
        }

        // 1. Spring Data JPA의 Pageable 객체 생성 (프론트는 보통 1페이지부터 시작하므로 -1 처리)
        int pageNumber = Math.max(page - 1, 0);
        Pageable pageable = PageRequest.of(pageNumber, size, Sort.by("fdYmd").descending());

        // 2. DB에서 경찰서 ID를 조건으로 데이터 조회
        Page<PoliceLostItem> items = policeLostItemRepository.findByPoliceStationId(policeStation.getId(), pageable);

        // 3. 엔티티를 프론트엔드 응답용 DTO로 변환
        return items.stream()
                .map(item -> PoliceItemResponse.builder()
                        .id(item.getAtcId())
                        .name(item.getPrdtNm())
                        .description(item.getFdSbjt())
                        .category(item.getCategoryName())
                        // 이미지가 있으면 리스트로 만들고, 없으면 빈 리스트
                        .images(item.getFdFilePathImg() != null && !item.getFdFilePathImg().isEmpty()
                                ? List.of(item.getFdFilePathImg())
                                : Collections.emptyList())
                        .lostDate(item.getFdYmd())
                        .location(policeStation.getName())
                        .build())
                .collect(Collectors.toList());
    }

    @CacheEvict(value = "myMarkers", key = "#userId")
    @Transactional
    public LostItemResponseDto createLostItem(LostItemRequestDto request, Long userId) {
        Member member = memberRepository.findById(userId).orElseThrow(() -> new IllegalArgumentException("유저를 찾을 수 없습니다."));

        String address = request.getLocation() != null ? request.getLocation() : "";
        String[] addressParts = address.split(" ");

        String sido = addressParts.length > 0 ? addressParts[0] : "";
        String sigungu = addressParts.length > 1 ? addressParts[1] : "";
        // 3번째 단어부터 끝까지는 모두 읍면동/상세주소로 합침
        String eupmyeondong = addressParts.length > 2
                ? String.join(" ", Arrays.copyOfRange(addressParts, 2, addressParts.length))
                : "";

        GeometryFactory geometryFactory = new GeometryFactory(new PrecisionModel(), 4326);
//        Coordinate coordinate = kakaoGeoService.getCoordinateByAddress(request.getLocation());
//        Point locationPoint = geometryFactory.createPoint(coordinate);
        // 사용자가 준 좌표 이용하기 but, 좌표 이상하게 하면?...음.. 둘중 고민 근데 등록할때마다 api호출하는건 좀 그렇긴하네
        Point locationPoint = geometryFactory.createPoint(
                new Coordinate(request.getLongitude(), request.getLatitude())
        );
        UserMarker userMarker = UserMarker.builder()
                .user(member)
                .name(request.getName())
                .description(request.getDescription())
                .category(request.getCategory())
                .lostDate(request.getLostDate())
                .address(address)
                .sido(sido)
                .sigungu(sigungu)
                .eupmyeondong(eupmyeondong)
                .latitude(request.getLatitude())
                .longitude(request.getLongitude())
                .location(locationPoint)
                .lostLocationDetail(request.getLocationDetail())
                .images(request.getImages())
                .build();

        UserMarker savedMarker = markerRepository.save(userMarker);
        return LostItemResponseDto.builder()
                .id(savedMarker.getId())
                .userId(member.getId())
                .build();
    }

    @Cacheable(value = "myMarkers", key = "#memberId")
    @Transactional(readOnly = true)
    public List<MyMarkerResponse> getUserMarkersById(Long memberId) {
        List<UserMarker> markers = userMarkerRepository.findByUserId(memberId);

        return markers.stream()
                .map(MyMarkerResponse::fromEntity)
                .collect(Collectors.toList());
    }

    @CacheEvict(value = "myMarkers", key = "#memberId")
    @Transactional
    public void deleteUserMarker(Long memberId, Long markerId) {
        UserMarker marker = userMarkerRepository.findById(markerId)
                .orElseThrow(() -> new IllegalArgumentException("해당 마커를 찾을 수 없습니다."));

        if(marker.getUser().getId().equals(memberId)) {
            marker.setDeleted(true);
        }
    }

    @CacheEvict(value = "myMarkers", key = "#memberId")
    @Transactional
    public void changeMarkerStatus(Long memberId, Long markerId, UserMarkerStatus status) {
        UserMarker marker = userMarkerRepository.findById(markerId)
                .orElseThrow(() -> new IllegalArgumentException("해당 마커를 찾을 수 없습니다."));

        if(marker.getUser().getId().equals(memberId)) {
            marker.setStatus(status);
        }
    }
}