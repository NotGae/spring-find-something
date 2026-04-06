package com.notgae.findsomething.marker;

import com.notgae.findsomething.external.policeExternal.dtos.PoliceItemDto;
import com.notgae.findsomething.external.policeExternal.services.PoliceStationQueryService;
import com.notgae.findsomething.marker.dtos.MarkerResponse;
import com.notgae.findsomething.marker.dtos.PoliceItemResponse;
import com.notgae.findsomething.marker.enums.Category;
import com.notgae.findsomething.marker.entity.PoliceStationMarker;
import com.notgae.findsomething.marker.entity.UserMarker;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.locationtech.jts.geom.Polygon;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MarkerServiceTest {

    @Mock
    private MarkerRepository markerRepository;

    @Mock
    private PoliceStationQueryService policeStationQueryService;

    @InjectMocks
    private MarkerService markerService;

    @Test
    @DisplayName("지도 영역 내의 마커 조회 시 유저 마커와 경찰서 마커가 각각 알맞은 DTO로 변환된다")
    void getMarkersWithinBounds_Success() {
        // given
        UserMarker userMarker = UserMarker.builder()
                .id(1L)
                .name("분실된 아이폰")
                .latitude(37.5665)
                .longitude(126.9780)
                .description("검은색 케이스")
                .category(Category.PHONE) // 본인 프로젝트의 Enum 에 맞게 수정
                .lostDate(LocalDate.now())
                .build();

        PoliceStationMarker policeMarker = PoliceStationMarker.builder()
                .id(2L)
                .name("서울중부경찰서")
                .latitude(37.5670)
                .longitude(126.9790)
                .address("서울시 중구")
                .build();

        // Repository가 호출되면 위 두 개의 마커를 반환하도록 Mocking
        when(markerRepository.findMarkersWithinScreen(any(Polygon.class)))
                .thenReturn(List.of(userMarker, policeMarker));

        // when
        List<MarkerResponse> responses = markerService.getMarkersWithinBounds(37.0, 126.0, 38.0, 127.0);

        // then
        assertThat(responses).hasSize(2);

        // 1. 유저 마커 검증
        MarkerResponse userResponse = responses.get(0);
        assertThat(userResponse.getType()).isEqualTo("user");
        assertThat(userResponse.getItemInfo()).isNotNull();
        assertThat(userResponse.getItemInfo().getDescription()).isEqualTo("검은색 케이스");

        // 2. 경찰서 마커 검증
        MarkerResponse policeResponse = responses.get(1);
        assertThat(policeResponse.getType()).isEqualTo("police");
        assertThat(policeResponse.getItemInfo()).isNull(); // 경찰서 마커는 itemInfo가 null이어야 함
    }

    @Test
    @DisplayName("경찰서 마커 ID로 상세 분실물 조회 시 외부 API를 호출하여 프론트 응답용 DTO로 변환한다")
    void getPoliceItems_Success() {
        // given
        Long markerId = 2L;
        PoliceStationMarker policeMarker = PoliceStationMarker.builder()
                .id(markerId)
                .name("서울중부경찰서")
                .address("서울시 중구")
                .build();

        // 본인 프로젝트의 PoliceItemDto 구조에 맞게 Mock 데이터 생성
        PoliceItemDto mockExternalItem = PoliceItemDto.builder()
                .atcId("testId")
                .prdtNm("주운 지갑")
                .fdSbjt("갈색 가죽 지갑")
                .categoryName("지갑")
                .fdYmd(LocalDate.now().toString())
                .build();

        when(markerRepository.findById(markerId)).thenReturn(Optional.of(policeMarker));

        // MarkerService에서 고정값(page=1, size=30)으로 호출한다고 가정
        when(policeStationQueryService.getPoliceStationItems(eq(markerId), anyInt(), anyInt()))
                .thenReturn(List.of(mockExternalItem));

        // when
        List<PoliceItemResponse> responses = markerService.getPoliceItems(markerId);

        // then
        assertThat(responses).hasSize(1);
        assertThat(responses.get(0).getName()).isEqualTo("주운 지갑");
        assertThat(responses.get(0).getLocation()).isEqualTo("서울중부경찰서"); // 엔티티의 이름이 매핑되었는지 확인

        // 외부 서비스가 1번 호출되었는지 검증
        verify(policeStationQueryService, times(1)).getPoliceStationItems(markerId, 1, 30);
    }

    @Test
    @DisplayName("유저 마커 ID로 경찰서 분실물을 조회하려고 하면 예외가 발생한다")
    void getPoliceItems_Fail_WhenNotPoliceMarker() {
        // given
        Long markerId = 1L;
        UserMarker userMarker = UserMarker.builder().id(markerId).build();

        when(markerRepository.findById(markerId)).thenReturn(Optional.of(userMarker));

        // when & then
        assertThatThrownBy(() -> markerService.getPoliceItems(markerId))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("해당 마커는 경찰서가 아닙니다.");
    }
}