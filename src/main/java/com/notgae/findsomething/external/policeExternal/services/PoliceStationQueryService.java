package com.notgae.findsomething.external.policeExternal.services;

import com.notgae.findsomething.external.policeExternal.PoliceApiClient;
import com.notgae.findsomething.external.policeExternal.dtos.PoliceItemDto;
import com.notgae.findsomething.marker.entity.PoliceStationMarker;
import com.notgae.findsomething.marker.repository.PoliceStationMarkerRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PoliceStationQueryService {
    private final PoliceStationMarkerRepository policeStationMarkerRepository;
    private final PoliceApiClient policeApiClient;

    public List<PoliceItemDto> getPoliceStationItems(Long stationId, int page, int size) {
        PoliceStationMarker station = policeStationMarkerRepository.findById(stationId)
                .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 경찰서입니다."));

        log.info("======== [경찰서 마커 조회 디버깅] ========");
        log.info("1. ID: {}", station.getId());
        log.info("2. Name (부모필드): {}", station.getName());
        log.info("3. Address (부모필드): {}", station.getAddress());
        log.info("4. Sido (부모필드): {}", station.getSido());
        log.info("5. Sigungu (부모필드): {}", station.getSigungu());
        log.info("6. Type (자식필드): {}", station.getType());
        log.info("7. Tel (자식필드): {}", station.getTel());
        log.info("=========================================");
        // --- 순차적 재시도(Fallback) 로직 시작 ---

        List<PoliceItemDto> result = policeApiClient.fetchItemsByAddress(station.getName(), page, size);

        return result;
    }

    private String parseRegionAddress(String fullAddress) {
        if (fullAddress == null) return "";
        String[] parts = fullAddress.split(" ");
        if (parts.length >= 2) {
            return parts[0] + " " + parts[1];
        }
        return fullAddress;
    }
}