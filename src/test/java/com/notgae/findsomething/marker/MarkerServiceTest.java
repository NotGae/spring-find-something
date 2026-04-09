package com.notgae.findsomething.marker;

import com.notgae.findsomething.external.policeExternal.dtos.PoliceItemDto;
import com.notgae.findsomething.external.policeExternal.services.PoliceStationQueryService;
import com.notgae.findsomething.marker.dtos.MarkerResponse;
import com.notgae.findsomething.marker.dtos.MyMarkerResponse;
import com.notgae.findsomething.marker.dtos.PoliceItemResponse;
import com.notgae.findsomething.marker.enums.Category;
import com.notgae.findsomething.marker.entity.PoliceStationMarker;
import com.notgae.findsomething.marker.entity.UserMarker;
import com.notgae.findsomething.marker.enums.UserMarkerStatus;
import com.notgae.findsomething.marker.repository.MarkerRepository;
import com.notgae.findsomething.marker.repository.UserMarkerRepository;
import com.notgae.findsomething.member.Member;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.locationtech.jts.geom.Polygon;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MarkerServiceTest {
    @Mock
    private UserMarkerRepository userMarkerRepository;
    @Mock
    private MarkerRepository markerRepository;

    @Mock
    private PoliceStationQueryService policeStationQueryService;

    @InjectMocks
    private MarkerService markerService;
    private Member mockMember;
    private UserMarker mockMarker;
    @BeforeEach
    void setUp() {
        // 테스트용 가짜(Mock) 유저 생성
        mockMember = Member.builder()
                .email("test@example.com")
                .displayName("테스트유저")
                .build();
        ReflectionTestUtils.setField(mockMember, "id", 1L); // ID 강제 주입

        // 🚨 수정된 부분: 테스트용 가짜(Mock) 분실물 마커 생성 시 필수 값 추가
        mockMarker = UserMarker.builder()
                .user(mockMember)
                .name("테스트 지갑")
                .category(Category.PHONE) // Enum에 맞게 추가 (예: Category.WALLET 등)
                .lostDate(LocalDate.now()) // NPE 방지를 위해 추가
                .address("서울시 어딘가")    // NPE 방지를 위해 추가
                .status(UserMarkerStatus.ACTIVE)
                .build();
        ReflectionTestUtils.setField(mockMarker, "id", 100L); // 마커 ID 강제 주입
    }
    @Test
    @DisplayName("나의 분실물 목록 조회 테스트 - 성공")
    void getUserMarkersById_Success() {
        // given: 1번 유저로 조회하면 mockMarker 리스트가 반환된다고 가정
        when(userMarkerRepository.findByUserId(1L)).thenReturn(List.of(mockMarker));

        // when: 서비스 메서드 실행
        List<MyMarkerResponse> result = markerService.getUserMarkersById(1L);

        // then: 결과 검증
        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals("테스트 지갑", result.get(0).getName());
        verify(userMarkerRepository, times(1)).findByUserId(1L);
    }

    @Test
    @DisplayName("분실물 삭제 테스트 - 본인 소유일 때 성공")
    void deleteUserMarker_Success() {
        // given: 100번 마커를 조회하면 mockMarker가 반환됨
        when(userMarkerRepository.findById(100L)).thenReturn(Optional.of(mockMarker));

        // when: 1번 유저(주인)가 100번 마커 삭제 요청
        markerService.deleteUserMarker(1L, 100L);

        // then: delete 로직이 정상적으로 1회 호출되었는지 검증
        verify(userMarkerRepository, times(1)).delete(mockMarker);
    }

    @Test
    @DisplayName("분실물 상태 변경 테스트 - RESOLVED로 변경 성공")
    void changeMarkerStatus_Success() {
        // given: 100번 마커 조회
        when(userMarkerRepository.findById(100L)).thenReturn(Optional.of(mockMarker));

        // 상태가 변경되기 전에는 ACTIVE인지 확인
        assertEquals(UserMarkerStatus.ACTIVE, mockMarker.getStatus());

        // when: 1번 유저(주인)가 상태를 RESOLVED(찾음 완료)로 변경 요청
        markerService.changeMarkerStatus(1L, 100L, UserMarkerStatus.RESOLVED);

        // then: 상태가 정상적으로 RESOLVED로 변경되었는지 검증
        assertEquals(UserMarkerStatus.RESOLVED, mockMarker.getStatus());
    }

    @Test
    @DisplayName("권한 없는 유저의 삭제 또는 상태 변경 요청 - 무시 또는 예외 발생")
    void markerAction_Fail_Unauthorized() {
        // given: 100번 마커의 주인은 1번 유저임
        when(userMarkerRepository.findById(100L)).thenReturn(Optional.of(mockMarker));

        // when: 2번 유저(해커)가 100번 마커를 삭제하려 시도
        markerService.deleteUserMarker(2L, 100L);
        markerService.changeMarkerStatus(2L, 100L, UserMarkerStatus.RESOLVED);

        // then: delete가 절대 호출되지 않았어야 함 (권한 없음)
        verify(userMarkerRepository, never()).delete(any());

        // 상태도 여전히 ACTIVE로 유지되어야 함
        assertEquals(UserMarkerStatus.ACTIVE, mockMarker.getStatus());
    }
    @Test
    @DisplayName("지도 영역 내의 마커 조회 시 유저 마커와 경찰서 마커가 각각 알맞은 DTO로 변환된다")
    void getMarkersWithinBounds_Success() {
        // given
        UserMarker userMarker = UserMarker.builder()
                .id(1L)
                .user(mockMember)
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
        when(markerRepository.findMarkersWithinArea(any(Polygon.class)))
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
        List<PoliceItemResponse> responses = markerService.getPoliceItems(markerId, 1, 10);

        // then
        assertThat(responses).hasSize(1);
        assertThat(responses.get(0).getName()).isEqualTo("주운 지갑");
        assertThat(responses.get(0).getLocation()).isEqualTo("서울중부경찰서"); // 엔티티의 이름이 매핑되었는지 확인

        // 외부 서비스가 1번 호출되었는지 검증
        verify(policeStationQueryService, times(1)).getPoliceStationItems(markerId, 1, 10);
    }

    @Test
    @DisplayName("유저 마커 ID로 경찰서 분실물을 조회하려고 하면 예외가 발생한다")
    void getPoliceItems_Fail_WhenNotPoliceMarker() {
        // given
        Long markerId = 1L;
        UserMarker userMarker = UserMarker.builder().id(markerId).build();

        when(markerRepository.findById(markerId)).thenReturn(Optional.of(userMarker));

        // when & then
        assertThatThrownBy(() -> markerService.getPoliceItems(markerId, 1, 10))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("해당 마커는 경찰서가 아닙니다.");
    }
}