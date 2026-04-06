package com.notgae.findsomething.external.policeExternal.services;

import com.notgae.findsomething.external.policeExternal.PoliceApiClient;
import com.notgae.findsomething.external.policeExternal.dtos.PoliceItemDto;
import com.notgae.findsomething.marker.entity.PoliceStationMarker;
import com.notgae.findsomething.marker.repository.PoliceStationMarkerRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PoliceStationQueryServiceTest {

    @Mock
    private PoliceStationMarkerRepository policeStationMarkerRepository;

    @Mock
    private PoliceApiClient policeApiClient;

    @InjectMocks
    private PoliceStationQueryService policeStationQueryService;

    @Test
    @DisplayName("경찰서 분실물 조회 시, 전체 주소(address)로 외부 API를 호출해야 한다")
    void getPoliceStationItems_UsesRegionName() {
        // given
        Long stationId = 1L;

        // 🌟 1. 가짜 객체에 address 필드 값을 명시적으로 세팅해 줍니다.
        PoliceStationMarker mockStation = PoliceStationMarker.builder()
                .id(stationId)
                .name("노원지구대")
                .sido("서울특별시")
                .sigungu("노원구")
                .address("서울특별시 노원구 노원로17길 64번지") // 추가!
                .type("지구대") // (옵션) 로그에서 예쁘게 보고 싶다면 추가
                .tel("02-123-4567") // (옵션)
                .build();

        when(policeStationMarkerRepository.findById(stationId))
                .thenReturn(Optional.of(mockStation));

        PoliceItemDto mockItem = PoliceItemDto.builder()
                .prdtNm("분실된 지갑")
                .build();

        // 🌟 2. 전체 주소로 호출될 때 mockItem을 반환하도록 설정
        when(policeApiClient.fetchItemsByAddress(eq("서울특별시 노원구 노원로17길 64번지"), anyInt(), anyInt()))
                .thenReturn(List.of(mockItem));

        // when
        List<PoliceItemDto> result = policeStationQueryService.getPoliceStationItems(stationId, 1, 10);

        // then
        assertThat(result).hasSize(1);
        assertThat(result.get(0).getPrdtNm()).isEqualTo("분실된 지갑");

        // 🌟 3. 전체 주소로 정확히 호출되었는지 검증
        verify(policeApiClient).fetchItemsByAddress(eq("서울특별시 노원구 노원로17길 64번지"), eq(1), eq(10));
    }
}