package com.notgae.findsomething.external.policeExternal.services;

import com.notgae.findsomething.external.policeExternal.PoliceApiClient;
import com.notgae.findsomething.external.policeExternal.dtos.PoliceItemDto;
import com.notgae.findsomething.marker.dtos.PoliceItemKafkaDto;
import com.notgae.findsomething.marker.entity.PoliceStationMarker;
import com.notgae.findsomething.marker.repository.PoliceLostItemRepository;
import com.notgae.findsomething.marker.repository.PoliceStationMarkerRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;

@Slf4j
@Service
@RequiredArgsConstructor
public class PoliceItemSyncScheduler {
    // 🌟 API 요청 파라미터에 쓸 날짜 형식 (yyyyMMdd)
    private static final DateTimeFormatter API_DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMdd");

    private final PoliceDataCleanupService policeDataCleanupService;
    private final PoliceStationMarkerRepository policeStationMarkerRepository;
    private final PoliceLostItemRepository policeLostItemRepository;
    private final PoliceApiClient policeApiClient; // 🌟 새로 만든 API 클라이언트를 직접 주입
    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final ExecutorService policeExecutor;

    @EventListener(ApplicationReadyEvent.class)
    public void initPoliceDataOnStartup() {
        if (policeLostItemRepository.count() == 0) {
            log.info("초기 데이터 없음 → Full Sync 시작 (최근 30일치 전국 데이터 수집)");
            // 🌟 초기 구동 시에는 최근 한 달(30일)치 데이터를 긁어옵니다.
            CompletableFuture.runAsync(() -> executeBulkSync(30), policeExecutor);
        }
    }

    @Async("policeExecutor")
    @Scheduled(cron = "0 0 3 * * ?", zone = "Asia/Seoul") // 매일 새벽 3시
    public void scheduledSyncPoliceItems() {
        // 1. 오래된 데이터 먼저 청소
        policeDataCleanupService.cleanupOldData();

        log.info("정기 동기화 시작 (전국 기간 기반 조회)");
        // 🌟 매일 새벽에는 혹시 모를 누락을 방지하기 위해 최근 3일 치 데이터만 가볍게 긁어옵니다.
        executeBulkSync(3);
    }

    private void executeBulkSync(int daysAgo) {
        LocalDate today = LocalDate.now(ZoneId.of("Asia/Seoul"));
        LocalDate startDate = today.minusDays(daysAgo);

        // 🌟 1년 전 날짜 계산 로직 삭제됨 (oneYearAgo)

        String startYmd = startDate.format(API_DATE_FORMATTER);
        String endYmd = today.format(API_DATE_FORMATTER);

        log.info("전국 분실물 API 일괄 조회 기간: {} ~ {}", startYmd, endYmd);

        List<PoliceStationMarker> allStations = policeStationMarkerRepository.findAllPoliceStations();

        int pageNo = 1;
        int numOfRows = 1000;
        boolean hasNext = true;
        int totalProcessed = 0;

        while (hasNext) {
            try {
                List<PoliceItemDto> items = policeApiClient.fetchItemsByPeriod(startYmd, endYmd, pageNo, numOfRows);

                if (items == null || items.isEmpty()) {
                    hasNext = false;
                    break;
                }

                for (PoliceItemDto dto : items) {

                    // 1. 경찰청 API가 준 'depPlace(보관장소)' 텍스트를 기반으로 우리 DB 마커의 ID를 찾아냅니다!
                    Long stationId = findStationIdByDepPlace(dto.getDepPlace(), allStations);

                    // 매칭되는 파출소가 우리 DB에 없다면 이 분실물은 스킵합니다.
                    if (stationId == null) {
                        continue;
                    }

                    // 2. 매칭 성공! Kafka로 전송
                    PoliceItemKafkaDto kafkaDto = toKafkaDto(dto, stationId);
                    kafkaTemplate.send("police-data-topic", kafkaDto)
                            .whenComplete((res, ex) -> {
                                if (ex != null) log.error("Kafka 전송 실패: {}", dto.getAtcId());
                            });

                    totalProcessed++;
                }

                if (items.size() < numOfRows) {
                    hasNext = false;
                } else {
                    pageNo++;
                }

            } catch (Exception e) {
                log.error("기간 기반 동기화 중 에러 발생 (page: {})", pageNo, e);
                break;
            }
        }

        log.info("✨ 일괄 동기화 완료! 총 {} 건의 신규 분실물 데이터를 Kafka로 전송했습니다.", totalProcessed);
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

    private PoliceItemKafkaDto toKafkaDto(PoliceItemDto dto, Long policeStationId) {
        return PoliceItemKafkaDto.builder()
                .atcId(dto.getAtcId())
                .prdtNm(dto.getPrdtNm())
                .fdSbjt(dto.getFdSbjt())
                .categoryName(dto.getCategoryName())
                .fdFilePathImg(dto.getFdFilePathImg())
                .fdYmd(dto.getFdYmd())
                .clrNm(dto.getClrNm())
                .policeStationId(policeStationId)
                .build();
    }
}