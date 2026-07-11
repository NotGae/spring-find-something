package com.notgae.findsomething.external;

import com.notgae.findsomething.common.redis.RateLimiterService;
import com.notgae.findsomething.external.policeExternal.services.PoliceItemSyncScheduler;
import com.notgae.findsomething.external.policeExternal.services.PoliceStationSyncService;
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
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Police Sync", description = "경찰청 유실물 데이터 수동 동기화 API")
@SecurityRequirement(name = "JWT")
@RestController
@RequestMapping("/api/police-stations")
@RequiredArgsConstructor
@PreAuthorize("isAuthenticated()")
public class PoliceStationSyncController {

    private final PoliceStationSyncService policeStationSyncService;
    private final RateLimiterService rateLimiterService;
    private final PoliceItemSyncScheduler policeItemSyncScheduler;

    @Operation(summary = "단일 경찰서 유실물 동기화", description = "지정한 경찰서의 유실물 데이터를 경찰청 API에서 조회하여 동기화합니다. Redis 기반 rate limit이 적용됩니다.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "단일 경찰서 동기화 성공",
                    content = @Content(schema = @Schema(implementation = String.class))),
            @ApiResponse(responseCode = "401", description = "인증 필요", content = @Content),
            @ApiResponse(responseCode = "429", description = "동기화 요청 제한 초과", content = @Content)
    })
    @PostMapping("/{stationId}/sync")
    public ResponseEntity<String> syncSingleStation(
            @Parameter(description = "동기화할 경찰서 ID", example = "1") @PathVariable Long stationId,
            @Parameter(hidden = true) @AuthenticationPrincipal MemberDetails member) {
        rateLimiterService.checkAllowed(RateLimiterService.Policy.POLICE_SYNC, member.getId().toString());
        String resultMessage = policeStationSyncService.syncSingleStation(stationId);
        return ResponseEntity.ok(resultMessage);
    }

    @Operation(summary = "최근 유실물 강제 동기화", description = "관리자 권한으로 최근 3일치 경찰청 유실물 데이터 동기화를 백그라운드에서 실행합니다.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "관리자 수동 동기화 시작",
                    content = @Content(schema = @Schema(implementation = String.class))),
            @ApiResponse(responseCode = "403", description = "관리자 권한 필요", content = @Content)
    })
    @PostMapping("/admin/force-sync")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<String> forceScheduledSync() {

        policeItemSyncScheduler.scheduledSyncPoliceItems();

        return ResponseEntity.ok("✅ [어드민] 수동 정기 동기화(청소 + 최근 3일치 수집)가 백그라운드에서 시작되었습니다. 서버 로그를 확인해주세요.");
    }

    @Operation(summary = "전체 유실물 강제 동기화", description = "관리자 권한으로 경찰청 전체 유실물 데이터 동기화를 백그라운드에서 실행합니다.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "관리자 전체 동기화 시작",
                    content = @Content(schema = @Schema(implementation = String.class))),
            @ApiResponse(responseCode = "403", description = "관리자 권한 필요", content = @Content)
    })
    @PostMapping("/admin/force-sync-all")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<String> forceScheduledSyncAll() {

        policeItemSyncScheduler.scheduledSyncAllPoliceItems();

        return ResponseEntity.ok("✅ [어드민] 수동 정기 동기화(청소 + 전체데이터 수집)가 백그라운드에서 시작되었습니다. 서버 로그를 확인해주세요.");
    }
}
