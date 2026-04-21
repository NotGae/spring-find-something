package com.notgae.findsomething.marker.service;

import com.notgae.findsomething.marker.dtos.PoliceItemKafkaDto;
import com.notgae.findsomething.marker.entity.PoliceLostItem;
import com.notgae.findsomething.marker.entity.PoliceStationMarker;
// 💡 보다 명확한 PoliceStationMarkerRepository를 직접 주입받습니다.
import com.notgae.findsomething.marker.repository.PoliceStationMarkerRepository;
import com.notgae.findsomething.marker.repository.PoliceLostItemRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class PoliceDataKafkaConsumer {

    private final PoliceLostItemRepository policeLostItemRepository;
    // 💡 MarkerRepository 대신 PoliceStationMarkerRepository를 사용합니다.
    private final PoliceStationMarkerRepository policeStationMarkerRepository;

    @Transactional
    @KafkaListener(
            topics = "police-data-topic",
            groupId = "police-batch-group",
            concurrency = "3")
    public void consumePoliceDataBatch(List<PoliceItemKafkaDto> dtos) {
        if (dtos == null || dtos.isEmpty()) {
            return;
        }
        log.info("{}개의 경찰청 분실물 데이터 수신. DB 동기화를 시작합니다.", dtos.size());

        try {
            // 1. 이번 배치로 들어온 모든 atcId 목록 추출
            List<String> incomingAtcIds = dtos.stream()
                    .map(PoliceItemKafkaDto::getAtcId)
                    .toList();

            // 2. DB에 이미 존재하는 ID들을 단 한 번의 쿼리로 조회
            Set<String> existingIds = policeLostItemRepository.findExistingIdsIn(incomingAtcIds);

            // 3. 중복되지 않은 '신규' 데이터만 필터링
            List<PoliceItemKafkaDto> newDtos = dtos.stream()
                    .filter(dto -> !existingIds.contains(dto.getAtcId())) // 1차: DB 중복 제거
                    // 2차: 현재 배치(List) 안에 똑같은 atcId가 또 있다면 1개만 남김
                    .collect(Collectors.toMap(
                            PoliceItemKafkaDto::getAtcId,
                            dto -> dto,
                            (existing, replacement) -> existing // 중복 발생 시 앞의 데이터를 유지
                    ))
                    .values()
                    .stream()
                    .toList();

            if (newDtos.isEmpty()) {
                log.info("새로 추가할 분실물 데이터가 없습니다.");
                return;
            }

            // 4. 신규 데이터에 필요한 모든 PoliceStation ID를 중복 없이 추출
            Set<Long> requiredStationIds = newDtos.stream()
                    .map(PoliceItemKafkaDto::getPoliceStationId)
                    .collect(Collectors.toSet());

            // 5. 🚀 필요한 모든 PoliceStationMarker를 단 한 번의 쿼리로 조회하여 Map으로 변환 (두 번째 N+1 문제 해결!)
            Map<Long, PoliceStationMarker> stationMap = policeStationMarkerRepository.findAllById(requiredStationIds).stream()
                    .collect(Collectors.toMap(PoliceStationMarker::getId, station -> station));

            // 6. 신규 엔티티 리스트 생성
            List<PoliceLostItem> newItemsToSave = newDtos.stream()
                    .map(dto -> {
                        PoliceStationMarker station = stationMap.get(dto.getPoliceStationId());
                        if (station == null) {
                            // 이 경우는 데이터 정합성에 문제가 있는 상황. 로그를 남기고 건너뛴다.
                            log.warn("DB에 존재하지 않는 경찰서 ID가 참조되었습니다. 건너뜁니다. PoliceStationId: {}", dto.getPoliceStationId());
                            return null;
                        }
                        return PoliceLostItem.builder()
                                .atcId(dto.getAtcId())
                                .prdtNm(dto.getPrdtNm())
                                .fdSbjt(dto.getFdSbjt())
                                .categoryName(dto.getCategoryName())
                                .fdFilePathImg(dto.getFdFilePathImg())
                                .fdYmd(dto.getFdYmd())
                                .clrNm(dto.getClrNm())
                                .policeStation(station) // ✅ 이제 루프 안에서 DB 조회를 하지 않음
                                .build();
                    })
                    .filter(Objects::nonNull) // station이 null인 경우를 안전하게 제외
                    .toList();

            // 7. 리스트를 한 번에 저장 (Batch Insert)
            if (!newItemsToSave.isEmpty()) {
                policeLostItemRepository.saveAll(newItemsToSave);
                log.info("{}건의 신규 분실물 정보를 DB에 저장했습니다.", newItemsToSave.size());
            }

        } catch (Exception e) {
            log.error("경찰청 데이터 벌크 저장 중 오류 발생", e);
        }
    }
}