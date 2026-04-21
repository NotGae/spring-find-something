package com.notgae.findsomething.external;

import com.notgae.findsomething.external.policeExternal.services.PoliceStationSyncService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/police-stations")
@RequiredArgsConstructor
public class PoliceStationSyncController {

    private final PoliceStationSyncService policeStationSyncService;

    @PostMapping("/{stationId}/sync")
    public ResponseEntity<String> syncSingleStation(@PathVariable Long stationId) {
        try {
            // 비즈니스 로직은 서비스에게 모두 위임
            String resultMessage = policeStationSyncService.syncSingleStation(stationId);
            return ResponseEntity.ok(resultMessage);

        } catch (IllegalStateException e) {
            // 서비스에서 "하루에 한 번" 제한에 걸려 예외를 던지면 400 Bad Request 반환
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }
}