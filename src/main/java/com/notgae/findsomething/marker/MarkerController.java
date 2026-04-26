package com.notgae.findsomething.marker;

import com.notgae.findsomething.dtos.SliceResponse;
import com.notgae.findsomething.marker.dtos.*;
import com.notgae.findsomething.marker.enums.Category;
import com.notgae.findsomething.marker.enums.UserMarkerStatus;
import com.notgae.findsomething.marker.service.MarkerCommandService;
import com.notgae.findsomething.marker.service.MarkerQueryService;
import com.notgae.findsomething.member.dtos.MemberDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/markers")
@RequiredArgsConstructor
public class MarkerController {

    private final MarkerCommandService markerCommandService;
    private final MarkerQueryService markerQueryService;

    // 1. 영역 내 마커 목록 조회 (지도 이동 시)
    @GetMapping
    public ResponseEntity<Map<String, List<MarkerResponse>>> getMarkers(
            @RequestParam("swLat") double swLat,
            @RequestParam("swLng") double swLng,
            @RequestParam("neLat") double neLat,
            @RequestParam("neLng") double neLng
    ) {
        List<MarkerResponse> markers = markerQueryService.getMarkersWithinBounds(swLat, swLng, neLat, neLng);
        // 프론트엔드 명세서 구조 { "markers": [...] } 에 맞게 Map으로 감싸서 리턴
        return ResponseEntity.ok(Map.of("markers", markers));
    }

    // 2. 경찰서 보관 분실물 목록 조회 (경찰서 마커 클릭 시)
    @GetMapping("/police/{markerId}/items")
    public ResponseEntity<Map<String, SliceResponse>> getPoliceItems(
            @RequestParam(defaultValue = "1") int page, // 프론트엔드가 보낸 페이지 (0부터 시작)
            @RequestParam(defaultValue = "10") int size,
            @PathVariable("markerId") Long markerId
    ) {
        SliceResponse items = markerQueryService.getPoliceItems(markerId , page, size);
        // 프론트엔드 명세서 구조 { "items": [...] } 에 맞게 리턴
        return ResponseEntity.ok(Map.of("items", items));
    }

    @PostMapping("/register")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<LostItemResponseDto> registerLostItem(
            @RequestBody LostItemRequestDto request,
            @AuthenticationPrincipal MemberDetails auth) {

        // 1. 서비스로 로직 위임 (유저 ID와 요청 데이터 전달)
        LostItemResponseDto response = markerCommandService.createLostItem(request, auth.getId());

        // 2. 등록 완료된 데이터 반환
        return ResponseEntity.ok(response);
    }

    @GetMapping("/me")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Map<String, List<MyMarkerResponse>>> getMyMarkers(@AuthenticationPrincipal MemberDetails auth) {
        List<MyMarkerResponse> myMarkers = markerQueryService.getUserMarkersById(auth.getId());
        return ResponseEntity.ok(Map.of("markers", myMarkers));
    }
    @DeleteMapping("/{markerId}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Void> deleteUserMarker(@AuthenticationPrincipal MemberDetails auth,
                                 @PathVariable("markerId") Long markerId) {
        markerCommandService.deleteUserMarker(auth.getId(), markerId);

        return ResponseEntity.ok().build();
    }

    @PatchMapping("/{markerId}/status")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Void> changeMarkerStatus(
            @AuthenticationPrincipal MemberDetails auth,
            @PathVariable("markerId") Long markerId,
            @RequestBody MarkerStatusRequest request
    ) {
        UserMarkerStatus validStatus = UserMarkerStatus.fromString(request.status());

        markerCommandService.changeMarkerStatus(auth.getId(), markerId, validStatus);

        return ResponseEntity.ok().build();
    }

    @GetMapping("/categories")
    public ResponseEntity<List<String>> getCategories() {
        // Enum의 값들을 순회하며 description("지갑", "핸드폰" 등)만 뽑아서 리스트로 만듭니다.
        List<String> categories = Arrays.stream(Category.values())
                .map(Category::getDescription)
                .toList();

        // HTTP 캐시를 설정해서 프론트엔드 브라우저가 이 값을 하루(86400초) 동안 캐싱하게 만들면 아주 좋습니다.
        return ResponseEntity.ok()
                .header("Cache-Control", "max-age=86400")
                .body(categories);
    }
}