package com.notgae.findsomething.external.policeExternal.services;

import com.notgae.findsomething.external.policeExternal.dtos.PoliceItemDto;
import com.notgae.findsomething.marker.dtos.PoliceItemKafkaDto;
import com.notgae.findsomething.marker.entity.PoliceStationMarker;
import com.notgae.findsomething.marker.repository.PoliceLostItemRepository;
import com.notgae.findsomething.marker.repository.PoliceStationMarkerRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.context.event.EventListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Slf4j
@Service
@RequiredArgsConstructor
public class PoliceItemSyncScheduler {

    private final PoliceStationMarkerRepository policeStationMarkerRepository;
    private final PoliceLostItemRepository policeLostItemRepository;
    private final PoliceStationQueryService policeStationQueryService;

    // 🌟 KafkaTemplate 의존성 추가
    private final KafkaTemplate<String, Object> kafkaTemplate;

    @EventListener(ApplicationReadyEvent.class)
    public void initPoliceDataOnStartup() {
        long count = policeLostItemRepository.count();
        if (count == 0) {
            log.info("DB에 경찰청 분실물 데이터가 없습니다. 초기 데이터 수집을 비동기로 시작합니다.");
            CompletableFuture.runAsync(this::syncPoliceItems);
        }
    }

    @Scheduled(cron = "0 0 3 * * ?")
    public void syncPoliceItems() {
        log.info("경찰청 분실물 DB 동기화 배치를 시작합니다.");

        List<PoliceStationMarker> policeStations = policeStationMarkerRepository.findAllPoliceStations();
        ExecutorService executor = Executors.newFixedThreadPool(10);

        List<CompletableFuture<Void>> futures = policeStations.stream()
                .map(station -> CompletableFuture.runAsync(() -> {
                    processStation(station);
                }, executor))
                .toList();

        CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).join();
        executor.shutdown();

        log.info("경찰청 분실물 DB 동기화 배치가 완료되었습니다.");
    }

    private void processStation(PoliceStationMarker station) {
        try {
            int page = 0;
            int size = 100;
            String thresholdDate = LocalDate.now().minusYears(1).toString();

            while (true) {
                List<PoliceItemDto> apiItems = policeStationQueryService.getPoliceStationItems(station.getId(), page, size);

                if (apiItems == null || apiItems.isEmpty()) {
                    break;
                }

                // 1. 유효한 날짜의 데이터만 필터링 (1년 이내)
                List<PoliceItemDto> validItems = apiItems.stream()
                        .filter(dto -> {
                            String fdYmd = dto.getFdYmd() != null ? dto.getFdYmd() : "";
                            return fdYmd.isEmpty() || fdYmd.compareTo(thresholdDate) >= 0;
                        })
                        .toList();

                if (validItems.isEmpty()) {
                    break; // 유효한 데이터가 없으면 종료
                }

                // 🌟 최적화 1: DB에서 100개의 ID를 '단 한 번의 쿼리'로 존재하는지 싹 긁어옵니다.
                List<String> incomingIds = validItems.stream().map(PoliceItemDto::getAtcId).toList();
                Set<String> existingIds = policeLostItemRepository.findExistingIdsIn(incomingIds);

                int newlySavedCount = 0;

                // 2. 중복되지 않은 새 데이터만 Kafka로 전송
                for (PoliceItemDto dto : validItems) {
                    if (!existingIds.contains(dto.getAtcId())) { // 🌟 메모리(Set)에서 즉시 확인! (DB 안 감)

                        String fdYmd = dto.getFdYmd() != null ? dto.getFdYmd() : "";

                        PoliceItemKafkaDto kafkaDto = PoliceItemKafkaDto.builder()
                                .atcId(dto.getAtcId())
                                .prdtNm(dto.getPrdtNm())
                                .fdSbjt(dto.getFdSbjt())
                                .categoryName(dto.getCategoryName())
                                .fdFilePathImg(dto.getFdFilePathImg())
                                .fdYmd(fdYmd.isEmpty() ? null : fdYmd)
                                .clrNm(dto.getClrNm())
                                .policeStationId(station.getId())
                                .build();

                        // 🌟 최적화 2: Kafka 전송을 완전히 비동기로 흘려보냄 (콜백만 달아둠)
                        kafkaTemplate.send("police-data-topic", kafkaDto).whenComplete((result, ex) -> {
                            if (ex != null) {
                                log.error("Kafka 전송 실패 (atcId: {}): {}", kafkaDto.getAtcId(), ex.getMessage());
                            }
                        });

                        newlySavedCount++;
                    }
                }

                if (newlySavedCount == 0) {
                    log.debug("경찰서(ID: {}) 최신 데이터 동기화 완료.", station.getId());
                    break;
                }

                if (apiItems.size() < size) {
                    break;
                } else {
                    page++;
                    Thread.sleep(300); // API Rate Limit 방지
                }
            }
            Thread.sleep(500);

        } catch (Exception e) {
            log.error("경찰서(ID: {}) 데이터 동기화 중 에러 발생: {}", station.getId(), e.getMessage());
        }
    }

    @Scheduled(cron = "0 0 4 * * ?")
    @Transactional
    public void cleanupOldPoliceItems() {
        log.info("오래된 경찰청 분실물 데이터 정리를 시작합니다.");
        String thresholdDate = LocalDate.now().minusYears(1).toString();
        try {
            policeLostItemRepository.deleteOldItems(thresholdDate);
        } catch (Exception e) {
            log.error("데이터 정리 중 오류 발생: {}", e.getMessage());
        }
    }

    @CacheEvict(value = "policeItems", allEntries = true)
    @Scheduled(cron = "0 30 4 * * ?")
    public void clearPoliceItemsCacheSafely() {
        log.info("🧹 동기화 및 정리가 완료되어 경찰서 분실물 캐시를 초기화합니다.");
    }
}