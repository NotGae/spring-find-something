package com.notgae.findsomething.external.policeExternal.services;

import com.notgae.findsomething.external.policeExternal.dtos.PoliceItemDto;
import com.notgae.findsomething.marker.entity.PoliceLostItem;
import com.notgae.findsomething.marker.entity.PoliceStationMarker;
import com.notgae.findsomething.marker.repository.PoliceLostItemRepository;
import com.notgae.findsomething.marker.repository.PoliceStationMarkerRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class PoliceStationSyncService {

    // 🌟 스케줄러와 동일한 포매터 추가
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private final PoliceStationQueryService policeStationQueryService;
    private final PoliceLostItemRepository policeLostItemRepository;
    private final PoliceStationMarkerRepository policeStationMarkerRepository;
    private final RedisTemplate<String, String> redisTemplate;

    @Transactional
    // redisTemplate로 직접 해당 stationId + page들 전부 캐시 초기화.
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

        // 2. 외부 API 호출
        List<PoliceItemDto> apiItems = policeStationQueryService.getPoliceStationItems(stationId, 0, 100);

        if (apiItems == null || apiItems.isEmpty()) {
            return "새로 추가된 분실물이 없습니다.";
        }

        // 3. 🌟 필터링 로직 통일 (스케줄러와 완전히 동일한 검증 방식 적용)
        LocalDate oneYearAgo = LocalDate.now().minusYears(1);

        List<PoliceItemDto> validItems = apiItems.stream()
                .filter(dto -> {
                    try {
                        if (dto.getFdYmd() == null || dto.getFdYmd().isEmpty()) {
                            return false; // 날짜가 아예 없으면 버림
                        }
                        LocalDate fdYmd = LocalDate.parse(dto.getFdYmd(), DATE_FORMATTER);
                        return !fdYmd.isBefore(oneYearAgo); // 1년 전보다 이전 날짜가 '아닌' 것만 통과
                    } catch (Exception e) {
                        log.warn("날짜 파싱 실패로 데이터 동기화 스킵: atcId={}, fdYmd={}", dto.getAtcId(), dto.getFdYmd());
                        return false; // 날짜 형식이 이상한 데이터 버림
                    }
                })
                .toList();

        List<String> incomingIds = validItems.stream().map(PoliceItemDto::getAtcId).toList();

        // 유효한 데이터가 없으면 바로 리턴하여 불필요한 DB 쿼리 방지
        if (incomingIds.isEmpty()) {
            return "현재 이 관서의 모든 최신 분실물이 이미 반영되어 있습니다.";
        }

        Set<String> existingIds = policeLostItemRepository.findExistingIdsIn(incomingIds);


        // 4. 새 데이터 Entity 변환 및 저장
        List<PoliceLostItem> newItemsToSave = new ArrayList<>();

        Set<String> memoryDuplicationCheck = new HashSet<>();

        for (PoliceItemDto dto : validItems) {
            String atcId = dto.getAtcId();

            if (!existingIds.contains(atcId) && !memoryDuplicationCheck.contains(atcId)) {
                newItemsToSave.add(convertToEntity(dto, station));
                memoryDuplicationCheck.add(atcId); // 방금 대기열에 넣었다고 기록!
            }
        }

        if (!newItemsToSave.isEmpty()) {
            policeLostItemRepository.saveAll(newItemsToSave);

            Set<String> keysToDelete = redisTemplate.keys("policeItems::" + stationId + "-*");
            if (keysToDelete != null && !keysToDelete.isEmpty()) {
                redisTemplate.delete(keysToDelete);
            }

            return "성공적으로 최신 분실물 " + newItemsToSave.size() + "건을 업데이트했습니다!";
        } else {
            return "현재 이 관서의 모든 최신 분실물이 이미 반영되어 있습니다.";
        }
    }

    private PoliceLostItem convertToEntity(PoliceItemDto dto, PoliceStationMarker station) {
        return PoliceLostItem.builder()
                .atcId(dto.getAtcId())
                .prdtNm(dto.getPrdtNm())
                .fdSbjt(dto.getFdSbjt())
                .categoryName(dto.getCategoryName())
                .fdFilePathImg(dto.getFdFilePathImg())
                .fdYmd(dto.getFdYmd()) // 필터링에서 이미 검증했으므로 안전하게 들어감
                .clrNm(dto.getClrNm())
                .policeStation(station)
                .build();
    }
}