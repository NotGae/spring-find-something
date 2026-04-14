package com.notgae.findsomething.marker.service;

import com.notgae.findsomething.marker.dtos.PoliceItemKafkaDto;
import com.notgae.findsomething.marker.entity.PoliceLostItem;
import com.notgae.findsomething.marker.entity.PoliceStationMarker;
import com.notgae.findsomething.marker.repository.MarkerRepository;
import com.notgae.findsomething.marker.repository.PoliceLostItemRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class PoliceDataKafkaConsumer {

    private final PoliceLostItemRepository policeLostItemRepository;
    private final MarkerRepository markerRepository;

    @Transactional
// 🌟 concurrency = "3" : 컨슈머 3개가 병렬로 달라붙어 초고속으로 DB에 Insert 합니다.
    @KafkaListener(topics = "police-data-topic", groupId = "police-batch-group", concurrency = "3")
    public void consumePoliceData(PoliceItemKafkaDto dto) {
        try {
            // 중복 데이터 2차 방어 (파티션 특성상 혹시 모를 중복 방지)
            if (policeLostItemRepository.existsById(dto.getAtcId())) {
                return;
            }

            PoliceStationMarker station = (PoliceStationMarker) markerRepository.findById(dto.getPoliceStationId())
                    .orElse(null);

            if (station != null) {
                PoliceLostItem newItem = PoliceLostItem.builder()
                        .atcId(dto.getAtcId())
                        .prdtNm(dto.getPrdtNm())
                        .fdSbjt(dto.getFdSbjt())
                        .categoryName(dto.getCategoryName())
                        .fdFilePathImg(dto.getFdFilePathImg())
                        .fdYmd(dto.getFdYmd())
                        .clrNm(dto.getClrNm()) // 🌟 색상 필드 적용
                        .policeStation(station)
                        .build();

                policeLostItemRepository.save(newItem);
                log.info("Kafka Consume 완료 -> DB 저장: {}", dto.getAtcId());
            }
        } catch (Exception e) {
            log.error("경찰청 데이터 배치 저장 중 오류 발생 (atcId: {})", dto.getAtcId(), e);
        }
    }
}