package com.notgae.findsomething.marker;

import com.notgae.findsomething.baseEntity.BaseMapEntity;
import com.notgae.findsomething.external.policeExternal.dtos.PoliceItemDto;
import com.notgae.findsomething.external.policeExternal.services.PoliceStationQueryService;
import com.notgae.findsomething.kakaoExternal.KakaoGeoService;
import com.notgae.findsomething.marker.dtos.LostItemRequestDto;
import com.notgae.findsomething.marker.dtos.LostItemResponseDto;
import com.notgae.findsomething.marker.dtos.MarkerResponse;
import com.notgae.findsomething.marker.dtos.PoliceItemResponse;
import com.notgae.findsomething.marker.entity.PoliceStationMarker;

import com.notgae.findsomething.marker.entity.UserMarker;
import com.notgae.findsomething.marker.enums.Category;
import com.notgae.findsomething.member.Member;
import com.notgae.findsomething.member.MemberRepository;
import lombok.RequiredArgsConstructor;
import org.locationtech.jts.geom.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MarkerService {

    private final MarkerRepository markerRepository;
    private final MemberRepository memberRepository;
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

        List<BaseMapEntity> markers = markerRepository.findMarkersWithinScreen(boundingBox);

        return markers.stream()
                .map(MarkerResponse::fromEntity)
                .collect(Collectors.toList());
    }

    public List<PoliceItemResponse> getPoliceItems(Long markerId, int page, int size) {

        // 1. markerId가 DB에 존재하는 경찰서 마커인지 확인 (경찰서 고유 ID 확보)
        BaseMapEntity entity = markerRepository.findById(markerId)
                .orElseThrow(() -> new IllegalArgumentException("해당 마커를 찾을 수 없습니다."));

        if (!(entity instanceof PoliceStationMarker policeStation)) {
            throw new IllegalArgumentException("해당 마커는 경찰서가 아닙니다.");
        }

        // 2. external 패키지의 서비스를 호출하여 경찰청 데이터(PoliceItemDto)를 가져옴
        // (참고: PoliceStationController에 있던 page, size 파라미터를 하드코딩하거나 추가로 받을 수 있습니다)
        List<PoliceItemDto> externalItems = policeStationQueryService.getPoliceStationItems(policeStation.getId(), page, size);

        // 3. 내부용 DTO(PoliceItemDto)를 프론트엔드 응답용 DTO(PoliceItemResponse)로 맵핑
        return externalItems.stream()
                .map(dto -> PoliceItemResponse.builder()
                        .id(dto.getAtcId().toString())
                        .name(dto.getPrdtNm())
                        .description(dto.getFdSbjt())
                        .category(dto.getCategoryName())
                        .images(dto.getFdFilePathImg() != null ? List.of(dto.getFdFilePathImg()) : Collections.emptyList())
                        .lostDate(dto.getFdYmd() != null ? dto.getFdYmd().toString() : null)
                        .location(policeStation.getName())
                        .build())
                .collect(Collectors.toList());
    }

    @Transactional
    public LostItemResponseDto createLostItem(LostItemRequestDto request, Long userId) {
        Member member = memberRepository.findById(userId).orElseThrow(() -> new IllegalArgumentException("유저를 찾을 수 없습니다."));
//        private String name;           // "아이폰 15 Pro"
//        private String description;    // "검은색 케이스..."
//        private String category;       // "핸드폰"
//        private LocalDate lostDate;    // "2026-03-25"
//        private String location;       // "서울 중구 명동"
//        private Double latitude;       // 37.5665
//        private Double longitude;      // 126.978
//        private List<String> images;   // ["https://s3.../img1.jpg", "https://s3.../img2.jpg"]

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
}