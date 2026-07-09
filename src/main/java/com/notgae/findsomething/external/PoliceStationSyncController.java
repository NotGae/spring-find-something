package com.notgae.findsomething.external;

import com.notgae.findsomething.common.redis.RateLimiterService;
import com.notgae.findsomething.external.policeExternal.services.PoliceItemSyncScheduler;
import com.notgae.findsomething.external.policeExternal.services.PoliceStationSyncService;
import com.notgae.findsomething.member.dtos.MemberDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/police-stations")
@RequiredArgsConstructor
@PreAuthorize("isAuthenticated()")
public class PoliceStationSyncController {

    private final PoliceStationSyncService policeStationSyncService;
    private final RateLimiterService rateLimiterService;
    private final PoliceItemSyncScheduler policeItemSyncScheduler;

    @PostMapping("/{stationId}/sync")
    public ResponseEntity<String> syncSingleStation(@PathVariable Long stationId,
                                                    @AuthenticationPrincipal MemberDetails member) {
        rateLimiterService.checkAllowed(RateLimiterService.Policy.POLICE_SYNC, member.getId().toString());
        // 비즈니스 로직은 서비스에게 모두 위임
        String resultMessage = policeStationSyncService.syncSingleStation(stationId);
        return ResponseEntity.ok(resultMessage);
    }

    @PostMapping("/admin/force-sync")
    @PreAuthorize("hasRole('ADMIN')") // 🌟 어드민 권한만 접근 가능하도록 설정
    public ResponseEntity<String> forceScheduledSync() {

        // 동기화 처리가 길어질 수 있으므로 백그라운드 스레드에서 실행 (API 응답은 즉시 반환)
        policeItemSyncScheduler.scheduledSyncPoliceItems();

        return ResponseEntity.ok("✅ [어드민] 수동 정기 동기화(청소 + 최근 3일치 수집)가 백그라운드에서 시작되었습니다. 서버 로그를 확인해주세요.");
    }

    @PostMapping("/admin/force-sync-all")
    @PreAuthorize("hasRole('ADMIN')") // 🌟 어드민 권한만 접근 가능하도록 설정
    public ResponseEntity<String> forceScheduledSyncAll() {

        // 동기화 처리가 길어질 수 있으므로 백그라운드 스레드에서 실행 (API 응답은 즉시 반환)
        policeItemSyncScheduler.scheduledSyncAllPoliceItems();

        return ResponseEntity.ok("✅ [어드민] 수동 정기 동기화(청소 + 전체데이터 수집)가 백그라운드에서 시작되었습니다. 서버 로그를 확인해주세요.");
    }
}