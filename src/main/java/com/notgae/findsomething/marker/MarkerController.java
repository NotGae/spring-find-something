package com.notgae.findsomething.marker;

import com.notgae.findsomething.dtos.SliceResponse;
import com.notgae.findsomething.marker.dtos.*;
import com.notgae.findsomething.marker.enums.Category;
import com.notgae.findsomething.marker.enums.UserMarkerStatus;
import com.notgae.findsomething.marker.service.MarkerCommandService;
import com.notgae.findsomething.marker.service.MarkerQueryService;
import com.notgae.findsomething.member.dtos.MemberDetails;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

@Tag(name = "Markers", description = "지도 영역 기반 마커 조회, 분실물 등록, 내 마커 관리 API")
@Slf4j
@RestController
@RequestMapping("/api/markers")
@RequiredArgsConstructor
public class MarkerController {

    private final MarkerCommandService markerCommandService;
    private final MarkerQueryService markerQueryService;

    @Operation(summary = "지도 영역 내 마커 조회", description = "카카오맵의 현재 남서/북동 좌표 범위 안에 있는 사용자 마커와 경찰서 마커를 조회합니다.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "마커 목록 조회 성공",
                    content = @Content(schema = @Schema(implementation = MarkerResponse.class)))
    })
    @GetMapping
    public ResponseEntity<Map<String, List<MarkerResponse>>> getMarkers(
            @Parameter(description = "남서쪽 위도", example = "37.5400") @RequestParam("swLat") double swLat,
            @Parameter(description = "남서쪽 경도", example = "126.9700") @RequestParam("swLng") double swLng,
            @Parameter(description = "북동쪽 위도", example = "37.5700") @RequestParam("neLat") double neLat,
            @Parameter(description = "북동쪽 경도", example = "127.0100") @RequestParam("neLng") double neLng
    ) {
        List<MarkerResponse> markers = markerQueryService.getMarkersWithinBounds(swLat, swLng, neLat, neLng);
        return ResponseEntity.ok(Map.of("markers", markers));
    }

    @Operation(summary = "사용자 마커 상세 조회", description = "사용자 마커를 클릭했을 때 상세 정보와 이미지 목록을 조회합니다.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "사용자 마커 상세 조회 성공",
                    content = @Content(schema = @Schema(implementation = ItemInfoResponse.class))),
            @ApiResponse(responseCode = "404", description = "사용자 마커를 찾을 수 없음", content = @Content)
    })
    @GetMapping("/user/{markerId}")
    public ResponseEntity<ItemInfoResponse> getUserMarkerDetail(
            @Parameter(description = "사용자 마커 ID", example = "1")
            @PathVariable("markerId") Long markerId
    ) {
        return ResponseEntity.ok(markerQueryService.getUserMarkerDetail(markerId));
    }

    @Operation(summary = "경찰서 보관 유실물 조회", description = "경찰서 마커를 클릭했을 때 해당 경찰서가 보관 중인 유실물 목록을 Slice 형태로 조회합니다.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "경찰서 보관 유실물 조회 성공",
                    content = @Content(schema = @Schema(implementation = SliceResponse.class))),
            @ApiResponse(responseCode = "404", description = "경찰서 마커를 찾을 수 없음", content = @Content)
    })
    @GetMapping("/police/{markerId}/items")
    public ResponseEntity<Map<String, SliceResponse>> getPoliceItems(
            @Parameter(description = "페이지 번호", example = "1") @RequestParam(defaultValue = "1") int page,
            @Parameter(description = "페이지 크기", example = "10") @RequestParam(defaultValue = "10") int size,
            @Parameter(description = "경찰서 마커 ID", example = "1") @PathVariable("markerId") Long markerId
    ) {
        SliceResponse items = markerQueryService.getPoliceItems(markerId, page, size);
        return ResponseEntity.ok(Map.of("items", items));
    }

    @Operation(summary = "분실물/습득물 마커 등록", description = "로그인한 사용자가 지도 좌표와 상세 정보를 입력하여 마커를 등록합니다.")
    @SecurityRequirement(name = "JWT")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "마커 등록 성공",
                    content = @Content(schema = @Schema(implementation = LostItemResponseDto.class))),
            @ApiResponse(responseCode = "401", description = "인증 필요", content = @Content)
    })
    @PostMapping("/register")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<LostItemResponseDto> registerLostItem(
            @RequestBody LostItemRequestDto request,
            @Parameter(hidden = true) @AuthenticationPrincipal MemberDetails auth) {

        LostItemResponseDto response = markerCommandService.createLostItem(request, auth.getId());
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "내 마커 목록 조회", description = "로그인한 사용자가 등록한 마커 목록을 조회합니다.")
    @SecurityRequirement(name = "JWT")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "내 마커 목록 조회 성공",
                    content = @Content(schema = @Schema(implementation = MyMarkerResponse.class))),
            @ApiResponse(responseCode = "401", description = "인증 필요", content = @Content)
    })
    @GetMapping("/me")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Map<String, List<MyMarkerResponse>>> getMyMarkers(
            @Parameter(hidden = true) @AuthenticationPrincipal MemberDetails auth) {
        List<MyMarkerResponse> myMarkers = markerQueryService.getUserMarkersById(auth.getId());
        return ResponseEntity.ok(Map.of("markers", myMarkers));
    }

    @Operation(summary = "내 마커 삭제", description = "로그인한 사용자가 본인이 등록한 마커를 삭제합니다.")
    @SecurityRequirement(name = "JWT")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "마커 삭제 성공"),
            @ApiResponse(responseCode = "403", description = "삭제 권한 없음", content = @Content),
            @ApiResponse(responseCode = "404", description = "마커를 찾을 수 없음", content = @Content)
    })
    @DeleteMapping("/{markerId}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Void> deleteUserMarker(
            @Parameter(hidden = true) @AuthenticationPrincipal MemberDetails auth,
            @Parameter(description = "삭제할 마커 ID", example = "1") @PathVariable("markerId") Long markerId) {
        markerCommandService.deleteUserMarker(auth.getId(), markerId);

        return ResponseEntity.ok().build();
    }

    @Operation(summary = "마커 상태 변경", description = "마커 상태를 ACTIVE, RESOLVED 등으로 변경합니다.")
    @SecurityRequirement(name = "JWT")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "상태 변경 성공"),
            @ApiResponse(responseCode = "400", description = "유효하지 않은 상태 값", content = @Content),
            @ApiResponse(responseCode = "403", description = "변경 권한 없음", content = @Content),
            @ApiResponse(responseCode = "404", description = "마커를 찾을 수 없음", content = @Content)
    })
    @PatchMapping("/{markerId}/status")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Void> changeMarkerStatus(
            @Parameter(hidden = true) @AuthenticationPrincipal MemberDetails auth,
            @Parameter(description = "상태를 변경할 마커 ID", example = "1") @PathVariable("markerId") Long markerId,
            @RequestBody MarkerStatusRequest request
    ) {
        UserMarkerStatus validStatus = UserMarkerStatus.fromString(request.status());

        markerCommandService.changeMarkerStatus(auth.getId(), markerId, validStatus);

        return ResponseEntity.ok().build();
    }

    @Operation(summary = "카테고리 목록 조회", description = "분실물/습득물 등록 화면에서 사용하는 카테고리 한글 이름 목록을 조회합니다.")
    @ApiResponse(responseCode = "200", description = "카테고리 목록 조회 성공")
    @GetMapping("/categories")
    public ResponseEntity<List<String>> getCategories() {
        List<String> categories = Arrays.stream(Category.values())
                .map(Category::getDescription)
                .toList();

        return ResponseEntity.ok()
                .header("Cache-Control", "max-age=86400")
                .body(categories);
    }
}