package com.notgae.findsomething.external.policeExternal.services;

import com.notgae.findsomething.external.policeExternal.dtos.PoliceItemDto;
import com.notgae.findsomething.marker.dtos.PoliceItemKafkaDto;
import com.notgae.findsomething.marker.entity.PoliceLostItem;
import com.notgae.findsomething.marker.entity.PoliceStationMarker;
import com.notgae.findsomething.marker.repository.PoliceLostItemRepository;
import com.notgae.findsomething.marker.repository.PoliceStationMarkerRepository;
import com.notgae.findsomething.marker.service.PoliceItemsCacheService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class PoliceLostItemPersistenceService {

    private final PoliceLostItemRepository policeLostItemRepository;
    private final PoliceStationMarkerRepository policeStationMarkerRepository;
    private final PoliceItemsCacheService policeItemsCacheService;

    @Transactional
    public int saveNewItems(List<PoliceItemDto> dtos, PoliceStationMarker station) {
        List<ItemCandidate> candidates = dtos.stream()
                .filter(dto -> isValidDate(dto.atcId(), dto.fdYmd()))
                .map(dto -> new ItemCandidate(dto.atcId(), station.getId(), station,
                        resolvedStation -> PoliceLostItem.of(dto, resolvedStation)))
                .toList();

        return saveCandidates(candidates);
    }

    @Transactional
    public int saveNewKafkaItems(List<PoliceItemKafkaDto> dtos) {
        List<ItemCandidate> candidates = dtos.stream()
                .filter(dto -> isValidDate(dto.atcId(), dto.fdYmd()))
                .map(dto -> new ItemCandidate(dto.atcId(), dto.policeStationId(), null,
                        station -> PoliceLostItem.of(dto, station)))
                .toList();

        return saveCandidates(candidates);
    }

    private int saveCandidates(List<ItemCandidate> candidates) {
        Map<String, ItemCandidate> uniqueCandidates = candidates.stream()
                .filter(candidate -> candidate.atcId() != null && candidate.stationId() != null)
                .collect(Collectors.toMap(ItemCandidate::atcId, Function.identity(),
                        (existing, replacement) -> existing, LinkedHashMap::new));

        if (uniqueCandidates.isEmpty()) {
            return 0;
        }

        Set<String> existingIds = policeLostItemRepository.findExistingIdsIn(
                List.copyOf(uniqueCandidates.keySet()));

        Set<Long> requiredStationIds = uniqueCandidates.values().stream()
                .filter(candidate -> candidate.station() == null)
                .map(ItemCandidate::stationId)
                .collect(Collectors.toSet());

        Map<Long, PoliceStationMarker> stationMap = policeStationMarkerRepository.findAllById(requiredStationIds)
                .stream()
                .collect(Collectors.toMap(PoliceStationMarker::getId, Function.identity()));

        List<ItemCandidate> newCandidates = uniqueCandidates.values().stream()
                .filter(candidate -> !existingIds.contains(candidate.atcId()))
                .toList();

        List<PoliceLostItem> newItems = newCandidates.stream()
                .map(candidate -> {
                    PoliceStationMarker station = candidate.station() != null
                            ? candidate.station()
                            : stationMap.get(candidate.stationId());
                    if (station == null) {
                        log.warn("DB에 존재하지 않는 경찰서 ID가 참조되었습니다. PoliceStationId: {}", candidate.stationId());
                        return null;
                    }
                    return candidate.entityFactory().apply(station);
                })
                .filter(Objects::nonNull)
                .toList();

        if (newItems.isEmpty()) {
            return 0;
        }

        policeLostItemRepository.saveAll(newItems);

        Set<Long> changedStationIds = newCandidates.stream()
                .map(ItemCandidate::stationId)
                .collect(Collectors.toSet());

        TransactionSynchronizationManager.registerSynchronization(
                new TransactionSynchronization() {
                    @Override
                    public void afterCommit() {
                        policeItemsCacheService.evictIfStationsChanged(changedStationIds);
                    }
                }
        );

        return newItems.size();
    }

    private boolean isValidDate(String atcId, String date) {
        boolean valid = PoliceItemRetentionPolicy.isWithinRetention(date);
        if (!valid) {
            log.warn("보관 기간을 벗어나거나 날짜 형식이 잘못된 데이터 스킵: atcId={}, fdYmd={}", atcId, date);
        }
        return valid;
    }

    private record ItemCandidate(
            String atcId,
            Long stationId,
            PoliceStationMarker station,
            Function<PoliceStationMarker, PoliceLostItem> entityFactory
    ) {
    }
}
