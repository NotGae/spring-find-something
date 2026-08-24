package com.notgae.findsomething.external.policeExternal.services;

import com.notgae.findsomething.external.policeExternal.PoliceApiClient;
import com.notgae.findsomething.external.policeExternal.PoliceApiException;
import com.notgae.findsomething.external.policeExternal.dtos.PoliceItemDto;
import com.notgae.findsomething.marker.dtos.PoliceItemKafkaDto;
import com.notgae.findsomething.marker.entity.PoliceStationMarker;
import com.notgae.findsomething.marker.repository.PoliceLostItemRepository;
import com.notgae.findsomething.marker.repository.PoliceStationMarkerRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.event.EventListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.atomic.AtomicBoolean;

@Slf4j
@Service
@RequiredArgsConstructor
public class PoliceItemSyncScheduler {
    private static final int MAX_API_ATTEMPTS = 3;
    private static final long API_RETRY_DELAY_MILLIS = 1_000L;

    private final PoliceDataCleanupService policeDataCleanupService;
    private final PoliceStationMarkerRepository policeStationMarkerRepository;
    private final PoliceLostItemRepository policeLostItemRepository;
    private final PoliceApiClient policeApiClient; // 🌟 새로 만든 API 클라이언트를 직접 주입
    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final ExecutorService policeExecutor;
    private final AtomicBoolean syncInProgress = new AtomicBoolean(false);

    @Value("${police.api.startup-sync-enabled:true}")
    private boolean startupSyncEnabled;

    @EventListener(ApplicationReadyEvent.class)
    public void initPoliceDataOnStartup() {
        if (!startupSyncEnabled) {
            log.info("경찰청 분실물 시작 동기화가 비활성화되어 있습니다.");
            return;
        }

        long existingCount = policeLostItemRepository.count();
        if (existingCount == 0) {
            log.info("초기 데이터 없음 → Full Sync 시작 (최근 30일치 전국 데이터 수집)");
        } else {
            log.info("기존 데이터 {}건 확인 → 최근 30일 누락 데이터 재검증 시작", existingCount);
        }
        CompletableFuture.runAsync(() -> runSync(30, false), policeExecutor);
    }

    @Async("policeExecutor")
    @Scheduled(cron = "0 0 3 * * ?", zone = "Asia/Seoul") // 매일 새벽 3시
    public void scheduledSyncPoliceItems() {
        log.info("정기 동기화 시작 (전국 기간 기반 조회)");
        runSync(3, true);
    }

    @Async("policeExecutor")
    public void scheduledSyncAllPoliceItems() {
        log.info("경찰청 분실물 데이터 동기화 시작");
        runSync(PoliceItemRetentionPolicy.RETENTION_DAYS, true);
    }

    private void runSync(int daysAgo, boolean cleanupBeforeSync) {
        if (!syncInProgress.compareAndSet(false, true)) {
            log.warn("이미 경찰청 분실물 동기화가 진행 중이므로 이번 요청을 건너뜁니다.");
            return;
        }

        try {
            if (cleanupBeforeSync) {
                policeDataCleanupService.cleanupOldData();
            }
            executeBulkSync(daysAgo);
        } catch (Exception e) {
            log.error("경찰청 분실물 동기화 실패 (조회 기간: 최근 {}일)", daysAgo, e);
        } finally {
            syncInProgress.set(false);
        }
    }

    private void executeBulkSync(int daysAgo) {
        LocalDate today = PoliceItemRetentionPolicy.today();
        LocalDate startDate = today.minusDays(daysAgo);


        String startYmd = startDate.format(PoliceItemRetentionPolicy.API_DATE_FORMATTER);
        String endYmd = today.format(PoliceItemRetentionPolicy.API_DATE_FORMATTER);

        log.info("전국 분실물 API 일괄 조회 기간: {} ~ {}", startYmd, endYmd);

        List<PoliceStationMarker> allStations = policeStationMarkerRepository.findAllPoliceStations();

        int pageNo = 1;
        int numOfRows = 1000;
        int totalReceived = 0;
        int totalMatched = 0;
        int totalUnmatched = 0;
        int totalPublished = 0;

        while (true) {
            List<PoliceItemDto> items = fetchPageWithRetry(startYmd, endYmd, pageNo, numOfRows);

            if (items.isEmpty()) {
                log.info("경찰청 API 정상 응답: page={} 조회 결과 0건", pageNo);
                break;
            }

            totalReceived += items.size();
            int pageMatched = 0;
            int pageUnmatched = 0;
            List<CompletableFuture<?>> publishFutures = new ArrayList<>();

            for (PoliceItemDto dto : items) {
                Long stationId = findStationIdByDepPlace(dto.depPlace(), allStations);

                if (stationId == null) {
                    pageUnmatched++;
                    continue;
                }

                PoliceItemKafkaDto kafkaDto = PoliceItemKafkaDto.of(dto, stationId);
                publishFutures.add(kafkaTemplate.send("police-data-topic", dto.atcId(), kafkaDto));
                pageMatched++;
            }

            CompletableFuture.allOf(publishFutures.toArray(CompletableFuture[]::new)).join();

            totalMatched += pageMatched;
            totalUnmatched += pageUnmatched;
            totalPublished += publishFutures.size();

            log.info("경찰청 동기화 페이지 처리: page={}, 수신={}, 매칭={}, 미매칭={}, Kafka발행={}",
                    pageNo, items.size(), pageMatched, pageUnmatched, publishFutures.size());

            if (items.size() < numOfRows) {
                break;
            }
            pageNo++;
        }

        log.info("경찰청 일괄 조회 및 Kafka 발행 완료: 수신={}, 매칭={}, 미매칭={}, Kafka발행={}",
                totalReceived, totalMatched, totalUnmatched, totalPublished);
    }

    private List<PoliceItemDto> fetchPageWithRetry(
            String startYmd, String endYmd, int pageNo, int numOfRows) {
        for (int attempt = 1; attempt <= MAX_API_ATTEMPTS; attempt++) {
            try {
                return policeApiClient.fetchItemsByPeriod(startYmd, endYmd, pageNo, numOfRows);
            } catch (PoliceApiException e) {
                if (attempt == MAX_API_ATTEMPTS) {
                    throw e;
                }

                log.warn("경찰청 API 조회 실패. 재시도합니다: page={}, attempt={}/{}",
                        pageNo, attempt, MAX_API_ATTEMPTS, e);
                waitBeforeRetry(attempt);
            }
        }

        throw new IllegalStateException("경찰청 API 재시도 흐름이 비정상적으로 종료되었습니다.");
    }

    private void waitBeforeRetry(int attempt) {
        try {
            Thread.sleep(API_RETRY_DELAY_MILLIS * attempt);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new PoliceApiException("경찰청 API 재시도 대기 중 인터럽트가 발생했습니다.", e);
        }
    }

    /**
     * 🌟 (핵심 로직) API에서 받은 "서울은평경찰서" 같은 글자를 우리 DB의 경찰서 엔티티와 매칭합니다.
     */
    private Long findStationIdByDepPlace(String depPlace, List<PoliceStationMarker> allStations) {
        if (depPlace == null || depPlace.trim().isEmpty()) return null;

        // 1. 정확히 이름이 일치하는지 먼저 검사 (가장 빠르고 정확함)
        for (PoliceStationMarker station : allStations) {
            if (depPlace.equals(station.getName())) {
                return station.getId();
            }
        }

        // 2. 포함되어 있는지 검사 (API: "서울은평경찰서", DB: "은평경찰서" 인 경우 매칭되도록)
        for (PoliceStationMarker station : allStations) {
            if (depPlace.contains(station.getName()) || station.getName().contains(depPlace)) {
                return station.getId();
            }
        }

        return null; // 끝까지 매칭되지 않으면 null 반환
    }
}
