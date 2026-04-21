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

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class PoliceDataKafkaConsumer {

    private final PoliceLostItemRepository policeLostItemRepository;
    private final MarkerRepository markerRepository;

    @Transactional
    // 🌟 리스트로 한 번에 여러 개(기본값 500개)를 받아옵니다.
    @KafkaListener(topics = "police-data-topic", groupId = "police-batch-group", concurrency = "3")
    public void consumePoliceDataBatch(List<PoliceItemKafkaDto> dtos) {
        try {
            // 1. 이번 배치로 들어온 아이템들의 ID 목록만 추출
            List<String> incomingIds = dtos.stream()
                    .map(PoliceItemKafkaDto::getAtcId)
                    .collect(Collectors.toList());

            Set<String> existingIds = policeLostItemRepository.findExistingIdsIn(incomingIds);

            // 3. 중복되지 않은 새로운 데이터만 필터링하여 엔티티로 변환
            List<PoliceLostItem> newItems = dtos.stream()
                    .filter(dto -> !existingIds.contains(dto.getAtcId()))
                    .map(dto -> {
                        PoliceStationMarker station = (PoliceStationMarker) markerRepository.findById(dto.getPoliceStationId())
                                .orElseThrow(() -> new IllegalArgumentException("해당 경찰서 마커를 찾을 수 없습니다. ID: " + dto.getPoliceStationId()));
                        return PoliceLostItem.builder()
                                .atcId(dto.getAtcId())
                                .prdtNm(dto.getPrdtNm())
                                .fdSbjt(dto.getFdSbjt())
                                .categoryName(dto.getCategoryName())
                                .fdFilePathImg(dto.getFdFilePathImg())
                                .fdYmd(dto.getFdYmd())
                                .clrNm(dto.getClrNm())
                                .policeStation(station)
                                .build();
                    })
                    .collect(Collectors.toList());

            // 4. 리스트를 한 번에 저장 (saveAll)
            if (!newItems.isEmpty()) {
                policeLostItemRepository.saveAll(newItems);
            }

        } catch (Exception e) {
            log.error("경찰청 데이터 벌크 저장 중 오류 발생", e);
        }
    }
}