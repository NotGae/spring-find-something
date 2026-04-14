package com.notgae.findsomething.external.KakaoExternal.services;

import com.notgae.findsomething.external.kakaoExternal.KakaoGeoService;
import com.notgae.findsomething.marker.entity.PoliceStationMarker;
import com.notgae.findsomething.marker.repository.PoliceStationMarkerRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.Commit;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest // 실제 스프링 컨텍스트를 로드하여 통합 테스트를 진행합니다.
@Transactional  // 테스트 후 데이터베이스 변경사항을 롤백합니다. (기본 동작)
class CoordinateSyncServiceTest {

    @Autowired
    private KakaoGeoService kakaoGeoService;

    @Autowired
    private PoliceStationMarkerRepository policeStationMarkerRepository;

    @Test
    @Commit // 🌟 중요: 이 테스트의 DB 변경사항은 롤백하지 않고 실제 DB에 커밋(반영)합니다.
    @DisplayName("DB에 저장된 0.0 좌표를 실제 위경도 값으로 업데이트하고 검증한다")
    void syncAndVerifyCoordinates() {
        // given: 테스트 실행 전, DB에 좌표가 0.0인 데이터가 있다고 가정

        // when: 좌표 동기화 서비스 실행
//        kakaoGeoService.upgradeAllCoordinatesByKeyword();


        // then: DB의 모든 경찰서 데이터가 업데이트되었는지 검증
        List<PoliceStationMarker> allStations = policeStationMarkerRepository.findAll();

        // 전체 데이터가 존재하는지 확인
        assertThat(allStations).isNotEmpty();

        for (PoliceStationMarker station : allStations) {
            // 1. 위도(latitude)가 0.0이 아닌지 확인
            assertThat(station.getLatitude())
                    .as(station.getName() + "의 위도가 0.0입니다.")
                    .isNotEqualTo(0.0);

            // 2. 경도(longitude)가 0.0이 아닌지 확인
            assertThat(station.getLongitude())
                    .as(station.getName() + "의 경도가 0.0입니다.")
                    .isNotEqualTo(0.0);

            // 3. PostGIS의 Point 타입인 location 필드가 null이 아닌지 확인 (@PreUpdate가 잘 동작했는지 검증)
            assertThat(station.getLocation())
                    .as(station.getName() + "의 location(Point) 필드가 null입니다.")
                    .isNotNull();
        }
    }
}
