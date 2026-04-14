package com.notgae.findsomething.marker.service;

import com.notgae.findsomething.marker.dtos.*;
import com.notgae.findsomething.marker.entity.UserMarker;
import com.notgae.findsomething.marker.enums.UserMarkerStatus;
import com.notgae.findsomething.marker.repository.MarkerRepository;
import com.notgae.findsomething.marker.repository.UserMarkerRepository;
import com.notgae.findsomething.member.Member;
import com.notgae.findsomething.member.MemberRepository;
import lombok.RequiredArgsConstructor;
import org.locationtech.jts.geom.*;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;

@Service
@RequiredArgsConstructor
@Transactional // 🌟 쓰기 트랜잭션 보장
public class MarkerCommandService {

    private final MarkerRepository markerRepository;
    private final UserMarkerRepository userMarkerRepository;
    private final MemberRepository memberRepository;

    @CacheEvict(value = "myMarkers", key = "#userId")
    public LostItemResponseDto createLostItem(LostItemRequestDto request, Long userId) {
        Member member = memberRepository.findById(userId).orElseThrow(() -> new IllegalArgumentException("유저를 찾을 수 없습니다."));

        String address = request.getLocation() != null ? request.getLocation() : "";
        String[] addressParts = address.split(" ");

        String sido = addressParts.length > 0 ? addressParts[0] : "";
        String sigungu = addressParts.length > 1 ? addressParts[1] : "";
        String eupmyeondong = addressParts.length > 2
                ? String.join(" ", Arrays.copyOfRange(addressParts, 2, addressParts.length))
                : "";

        GeometryFactory geometryFactory = new GeometryFactory(new PrecisionModel(), 4326);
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

    @CacheEvict(value = "myMarkers", key = "#memberId")
    public void deleteUserMarker(Long memberId, Long markerId) {
        UserMarker marker = userMarkerRepository.findById(markerId)
                .orElseThrow(() -> new IllegalArgumentException("해당 마커를 찾을 수 없습니다."));

        if(marker.getUser().getId().equals(memberId)) {
            marker.setDeleted(true);
        }
    }

    @CacheEvict(value = "myMarkers", key = "#memberId")
    public void changeMarkerStatus(Long memberId, Long markerId, UserMarkerStatus status) {
        UserMarker marker = userMarkerRepository.findById(markerId)
                .orElseThrow(() -> new IllegalArgumentException("해당 마커를 찾을 수 없습니다."));

        if(marker.getUser().getId().equals(memberId)) {
            marker.setStatus(status);
        }
    }
}