package com.notgae.findsomething.external.policeExternal.services;

import com.notgae.findsomething.external.policeExternal.PoliceApiClient;
import com.notgae.findsomething.external.policeExternal.dtos.PoliceItemDto;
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
    private final PoliceApiClient policeApiClient;

    public List<PoliceItemDto> getPoliceStationItems(String stationName, int page, int size) {
        log.debug("경찰서 분실물 외부 조회: stationName={}, page={}, size={}", stationName, page, size);
        return policeApiClient.fetchItemsByAddress(stationName, page, size);
    }
}
