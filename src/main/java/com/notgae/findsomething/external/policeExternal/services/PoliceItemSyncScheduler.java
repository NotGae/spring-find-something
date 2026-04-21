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

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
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
    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final ExecutorService policeExecutor; // ✅ 주입
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    @EventListener(ApplicationReadyEvent.class)
    public void initPoliceDataOnStartup() {
        if (policeLostItemRepository.count() == 0) {
            log.info("초기 데이터 없음 → Full Sync 시작");
            CompletableFuture.runAsync(() -> executeSync(true), policeExecutor);
        }
    }

    @Scheduled(cron = "0 0 3 * * ?")
    public void scheduledSyncPoliceItems() {
        log.info("정기 동기화 시작");
        executeSync(false);
    }

    private void executeSync(boolean isFullSync) {
        List<PoliceStationMarker> allStations = policeStationMarkerRepository.findAllPoliceStations();

        List<CompletableFuture<Void>> futures = allStations.stream()
                .map(station -> CompletableFuture.runAsync(
                        () -> processStation(station),
                        policeExecutor
                ))
                .toList();

        CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).join();

        log.info("동기화 완료");
    }

    private void processStation(PoliceStationMarker station) {
        try {
            Long stationId = station.getId();
            List<PoliceItemDto> items =
                    policeStationQueryService.getPoliceStationItems(stationId, 0, 100);

            if (items == null || items.isEmpty()) return;

            // 🌟 기준일 계산 (1년 전)
            LocalDate oneYearAgo = LocalDate.now().minusYears(1);

            for (PoliceItemDto dto : items) {
                // 🌟 필터링 로직 시작: 1년이 지난 데이터는 카프카로 아예 보내지 않음
                try {
                    LocalDate fdYmd = LocalDate.parse(dto.getFdYmd(), DATE_FORMATTER);
                    if (fdYmd.isBefore(oneYearAgo)) {
                        continue; // 1년 전 데이터면 다음 항목으로 건너뜀 (Skip)
                    }
                } catch (Exception e) {
                    log.warn("날짜 파싱 실패로 데이터 전송 스킵: atcId={}, fdYmd={}", dto.getAtcId(), dto.getFdYmd());
                    continue; // 날짜 형식이 이상한 쓰레기 데이터도 카프카로 안 보냄
                }
                // 🌟 필터링 로직 끝

                PoliceItemKafkaDto kafkaDto = toKafkaDto(dto, stationId);

                kafkaTemplate.send("police-data-topic", kafkaDto)
                        .whenComplete((res, ex) -> {
                            if (ex != null) {
                                log.error("Kafka 전송 실패: {}", dto.getAtcId());
                            }
                        });
            }

        } catch (Exception e) {
            log.error("관서 처리 실패: {}", station.getId(), e);
        }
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