package com.notgae.findsomething.external.policeExternal.services;

import com.notgae.findsomething.external.policeExternal.dtos.PoliceItemDto;
import com.notgae.findsomething.marker.entity.PoliceStationMarker;
import com.notgae.findsomething.marker.repository.PoliceStationMarkerRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDate;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class PoliceStationSyncService {

    private final PoliceStationQueryService policeStationQueryService;
    private final PoliceStationMarkerRepository policeStationMarkerRepository;
    private final RedisTemplate<String, String> redisTemplate;
    private final PoliceLostItemPersistenceService policeLostItemPersistenceService;

    @Transactional
    public String syncSingleStation(Long stationId) {

        // 1. "하루에 한 번" 제한 확인 (Redis)
        String today = LocalDate.now().toString();
        String redisKey = "sync:station:" + stationId + ":" + today;

        Boolean isFirstSyncToday = redisTemplate.opsForValue().setIfAbsent(redisKey, "SYNCED", Duration.ofDays(1));

        PoliceStationMarker station = policeStationMarkerRepository.findById(stationId)
                .orElseThrow(() -> new IllegalStateException("해당 관서 정보를 찾을 수 없습니다."));

        if (Boolean.FALSE.equals(isFirstSyncToday)) {
            throw new IllegalStateException("오늘은 이미 최신화가 완료되었습니다.");
        }

        station.updateSyncTime();

        List<PoliceItemDto> apiItems = policeStationQueryService.getPoliceStationItems(station.getName(), 0, 100);

        if (apiItems == null || apiItems.isEmpty()) {
            return "새로 추가된 분실물이 없습니다.";
        }

        int savedCount = policeLostItemPersistenceService.saveNewItems(apiItems, station);
        if (savedCount == 0) {
            return "현재 이 관서의 모든 최신 분실물이 이미 반영되어 있습니다.";
        }

        return "성공적으로 최신 분실물 " + savedCount + "건을 업데이트했습니다!";
    }
}
