package com.notgae.findsomething.marker.service;

import com.notgae.findsomething.marker.dtos.LostItemRequestDto;
import com.notgae.findsomething.marker.dtos.LostItemResponseDto;
import com.notgae.findsomething.marker.entity.UserMarker;
import com.notgae.findsomething.marker.enums.UserMarkerStatus;
import com.notgae.findsomething.marker.repository.MarkerRepository;
import com.notgae.findsomething.marker.repository.UserMarkerRepository;
import com.notgae.findsomething.member.Member;
import com.notgae.findsomething.member.MemberRepository;
import com.notgae.findsomething.s3.S3Service;
import com.notgae.findsomething.s3.S3TempImageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.GeometryFactory;
import org.locationtech.jts.geom.Point;
import org.locationtech.jts.geom.PrecisionModel;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional // 🌟 쓰기 트랜잭션 보장
public class MarkerCommandService {

    private final MarkerRepository markerRepository;
    private final UserMarkerRepository userMarkerRepository;
    private final MemberRepository memberRepository;

    private final S3Service s3Service;
    private final S3TempImageService s3TempImageService;

    @CacheEvict(value = "myMarkers", key = "#userId")
    public LostItemResponseDto createLostItem(LostItemRequestDto request, Long userId) {
        Member member = memberRepository.getReferenceById(userId);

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

        if (request.getImages() != null && !request.getImages().isEmpty()) {
            s3TempImageService.markAsSaved(request.getImages());
        }

        return LostItemResponseDto.builder()
                .id(savedMarker.getId())
                .userId(member.getId())
                .build();
    }

    @CacheEvict(value = "myMarkers", key = "#memberId")
    public void deleteUserMarker(Long memberId, Long markerId) {
        UserMarker marker = userMarkerRepository.findById(markerId)
                .orElseThrow(() -> new IllegalArgumentException("해당 마커를 찾을 수 없습니다."));

        if(marker.isOwner(memberId)) {

            // 🌟 1. S3에서 실제 파일 삭제 (비용 절감)
            if (marker.hasImages()) {
                try {
                    s3Service.deleteByUrls(marker.getImages());
                    marker.clearImages();
                } catch (Exception e) {
                    log.warn("마커 이미지들 S3 삭제 실패 (MarkerId: {}): {}", markerId, e.getMessage());
                }
            }

            // 🌟 3. 유저님의 의도대로 채팅 보존을 위해 Soft Delete 처리!
            marker.markAsDeleted();
        }
    }

    @CacheEvict(value = "myMarkers", key = "#memberId")
    public void changeMarkerStatus(Long memberId, Long markerId, UserMarkerStatus status) {
        UserMarker marker = userMarkerRepository.findById(markerId)
                .orElseThrow(() -> new IllegalArgumentException("해당 마커를 찾을 수 없습니다."));

        if(marker.isOwner(memberId)) {
            marker.changeStatus(status);
        }
    }
}