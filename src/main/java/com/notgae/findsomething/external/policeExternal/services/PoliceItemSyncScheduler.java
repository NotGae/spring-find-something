package com.notgae.findsomething.external.policeExternal.services;

import com.notgae.findsomething.external.policeExternal.dtos.PoliceItemDto;
import com.notgae.findsomething.marker.entity.PoliceLostItem;
import com.notgae.findsomething.marker.entity.PoliceStationMarker;
import com.notgae.findsomething.marker.repository.PoliceLostItemRepository;
import com.notgae.findsomething.marker.repository.PoliceStationMarkerRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.context.event.EventListener;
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

    /**
     * 🌟 1. Init 로직: 서버가 켜졌을 때 DB가 비어있으면 초기 동기화를 1회 실행합니다.
     */
    @EventListener(ApplicationReadyEvent.class)
    public void initPoliceDataOnStartup() {
        long count = policeLostItemRepository.count();
        if (count == 0) {
            log.info("DB에 경찰청 분실물 데이터가 없습니다. 초기 데이터 수집(최대 1년치)을 비동기로 시작합니다.");
            // 서버 톰캣 시작을 막지 않도록 비동기 스레드에서 실행시킵니다.
            CompletableFuture.runAsync(this::syncPoliceItems);
        } else {
            log.info("DB에 이미 경찰청 데이터가 존재하여 초기화 작업을 건너뜁니다. (현재 {}건)", count);
        }
    }

    /**
     * 매일 새벽 3시에 실행 (cron = 초 분 시 일 월 요일)
     */
    @CacheEvict(value = "policeItems", allEntries = true)
    @Scheduled(cron = "0 0 3 * * ?")
    public void syncPoliceItems() {
        log.info("경찰청 분실물 DB 동기화 배치를 시작합니다.");

        List<PoliceStationMarker> policeStations = policeStationMarkerRepository.findAllPoliceStations();

        int threadCount = 5;
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);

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
            // 🌟 2. 1년 전 날짜 기준선 계산 (예: "2023-04-13")
            String thresholdDate = LocalDate.now().minusYears(1).toString();

            while (true) {
                List<PoliceItemDto> apiItems = policeStationQueryService.getPoliceStationItems(station.getId(), page, size);

                if (apiItems == null || apiItems.isEmpty()) {
                    break;
                }

                int newlySavedCount = 0;

                for (PoliceItemDto dto : apiItems) {
                    String fdYmd = dto.getFdYmd() != null ? dto.getFdYmd().toString() : "";

                    // 🌟 1년 이전의 오래된 데이터면 저장하지 않고 무시!
                    if (!fdYmd.isEmpty() && fdYmd.compareTo(thresholdDate) < 0) {
                        continue;
                    }

                    if (!policeLostItemRepository.existsById(dto.getAtcId())) {
                        PoliceLostItem newItem = PoliceLostItem.builder()
                                .atcId(dto.getAtcId())
                                .prdtNm(dto.getPrdtNm())
                                .fdSbjt(dto.getFdSbjt())
                                .categoryName(dto.getCategoryName())
                                .fdFilePathImg(dto.getFdFilePathImg())
                                .fdYmd(fdYmd.isEmpty() ? null : fdYmd)
                                .clrNm(dto.getClrNm())
                                .policeStation(station)
                                .build();

                        policeLostItemRepository.save(newItem);
                        newlySavedCount++;
                    }
                }

                // 🌟 최적화 로직의 마법
                // 새로 저장된 게 0개라는 것은 -> "이미 DB에 있는 데이터"이거나 "전부 1년이 지난 데이터"라서 continue로 넘겨졌다는 뜻!
                if (newlySavedCount == 0) {
                    log.debug("경찰서(ID: {}) 최신 데이터 동기화 완료. (이후 페이지 생략)", station.getId());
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

        // 🌟 1년 전 날짜로 삭제 기준일 변경
        String thresholdDate = LocalDate.now().minusYears(1).toString();

        try {
            policeLostItemRepository.deleteOldItems(thresholdDate);
            log.info("데이터 정리 완료. 기준일({}) 이전의 데이터가 모두 삭제되었습니다.", thresholdDate);
        } catch (Exception e) {
            log.error("데이터 정리 중 오류 발생: {}", e.getMessage());
        }
    }
}