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
        ExecutorService executor = Executors.newFixedThreadPool(5);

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
            int page = 1;
            int size = 100;
            String thresholdDate = LocalDate.now().minusYears(1).toString();

            while (true) {
                List<PoliceItemDto> apiItems = policeStationQueryService.getPoliceStationItems(station.getId(), page, size);

                if (apiItems == null || apiItems.isEmpty()) {
                    break;
                }

                int newlySavedCount = 0;

                for (PoliceItemDto dto : apiItems) {
                    String fdYmd = dto.getFdYmd() != null ? dto.getFdYmd() : "";

                    if (!fdYmd.isEmpty() && fdYmd.compareTo(thresholdDate) < 0) {
                        continue;
                    }

                    // 🌟 최적화를 위해 DB에 있는지 확인만 하고, 실제 저장은 Kafka로 넘김
                    if (!policeLostItemRepository.existsById(dto.getAtcId())) {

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

                        // DB save() 대신 Kafka Topic으로 던지기
                        kafkaTemplate.send("police-data-topic", kafkaDto);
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
                    Thread.sleep(300);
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