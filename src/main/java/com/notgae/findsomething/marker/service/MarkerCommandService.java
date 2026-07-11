package com.notgae.findsomething.marker.service;

import com.notgae.findsomething.exceptions.PermissionDeniedException;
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

        String address = request.location() != null ? request.location() : "";
        String[] addressParts = address.split(" ");

        String sido = addressParts.length > 0 ? addressParts[0] : "";
        String sigungu = addressParts.length > 1 ? addressParts[1] : "";
        String eupmyeondong = addressParts.length > 2
                ? String.join(" ", Arrays.copyOfRange(addressParts, 2, addressParts.length))
                : "";

        GeometryFactory geometryFactory = new GeometryFactory(new PrecisionModel(), 4326);
        Point locationPoint = geometryFactory.createPoint(
                new Coordinate(request.longitude(), request.latitude())
        );

        UserMarker userMarker = UserMarker.of(request, member, address, sido, sigungu, eupmyeondong, locationPoint);

        UserMarker savedMarker = markerRepository.save(userMarker);

        if (request.images() != null && !request.images().isEmpty()) {
            s3TempImageService.markAsSaved(request.images());
        }

        return LostItemResponseDto.of(savedMarker.getId(), member.getId());
    }

    @CacheEvict(value = "myMarkers", key = "#memberId")
    public void deleteUserMarker(Long memberId, Long markerId) {
        UserMarker marker = userMarkerRepository.findById(markerId)
                .orElseThrow(() -> new IllegalArgumentException("해당 마커를 찾을 수 없습니다."));

        if (!marker.isOwner(memberId)) {
            throw new PermissionDeniedException("마커를 삭제할 권한이 없습니다.");
        }

        if (marker.hasImages()) {
            try {
                s3Service.deleteByUrls(marker.getImages());
                marker.clearImages();
            } catch (Exception e) {
                log.warn("마커 이미지들 S3 삭제 실패 (MarkerId: {}): {}", markerId, e.getMessage());
            }
        }
        marker.markAsDeleted();
    }

    @CacheEvict(value = "myMarkers", key = "#memberId")
    public void changeMarkerStatus(Long memberId, Long markerId, UserMarkerStatus status) {
        UserMarker marker = userMarkerRepository.findById(markerId)
                .orElseThrow(() -> new IllegalArgumentException("해당 마커를 찾을 수 없습니다."));

        if (!marker.isOwner(memberId)) {
            throw new PermissionDeniedException("마커 상태를 변경할 권한이 없습니다.");
        }
        marker.changeStatus(status);
    }
}