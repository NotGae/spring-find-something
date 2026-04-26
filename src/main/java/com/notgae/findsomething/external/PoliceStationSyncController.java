package com.notgae.findsomething.external;

import com.notgae.findsomething.common.redis.RateLimiterService;
import com.notgae.findsomething.external.policeExternal.services.PoliceStationSyncService;
import com.notgae.findsomething.member.dtos.MemberDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/police-stations")
@RequiredArgsConstructor
@PreAuthorize("isAuthenticated()")
public class PoliceStationSyncController {

    private final PoliceStationSyncService policeStationSyncService;
    private final RateLimiterService rateLimiterService;

    @PostMapping("/{stationId}/sync")
    public ResponseEntity<String> syncSingleStation(@PathVariable Long stationId,
                                                    @AuthenticationPrincipal MemberDetails member) {
        rateLimiterService.checkAllowed(RateLimiterService.Policy.POLICE_SYNC, member.getId().toString());
        // 비즈니스 로직은 서비스에게 모두 위임
        String resultMessage = policeStationSyncService.syncSingleStation(stationId);
        return ResponseEntity.ok(resultMessage);
    }
}