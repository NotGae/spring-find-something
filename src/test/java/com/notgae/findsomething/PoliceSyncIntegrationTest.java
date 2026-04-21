package com.notgae.findsomething;

import com.notgae.findsomething.external.policeExternal.services.PoliceItemSyncScheduler;
import com.notgae.findsomething.marker.dtos.PoliceItemKafkaDto;
import com.notgae.findsomething.marker.entity.PoliceStationMarker;
import com.notgae.findsomething.marker.repository.PoliceLostItemRepository;
import com.notgae.findsomething.marker.repository.PoliceStationMarkerRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.GeometryFactory;
import org.locationtech.jts.geom.Point;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test") // application-test.properties 적용
class PoliceSyncIntegrationTest {

    @Autowired
    private KafkaTemplate<String, Object> kafkaTemplate;

    @Autowired
    private PoliceLostItemRepository policeLostItemRepository;

    @Autowired
    private PoliceStationMarkerRepository policeStationMarkerRepository;

    // 🛑 🌟 핵심: 운영 코드의 스케줄러를 가짜(Mock)로 바꿔치기해서
    // 서버가 켜질 때 10개의 스레드가 폭주하는 것을 완벽하게 차단합니다!
    @MockitoBean
    private PoliceItemSyncScheduler policeItemSyncScheduler;

    private Long testStationId;

    @BeforeEach
    void setUp() {
        // 테스트 전 DB 초기화 (기존 데이터 삭제)
        policeLostItemRepository.deleteAllInBatch();

        // 🌟 PostGIS 공간 데이터(Point) 가짜 객체 생성 (SRID 4326 세팅)
        GeometryFactory geometryFactory = new GeometryFactory();
        Point dummyLocation = geometryFactory.createPoint(new Coordinate(126.9780, 37.5665)); // 경도, 위도
        dummyLocation.setSRID(4326);

        // 외래키(경찰서) 매핑을 위해 가짜 경찰서 데이터 1개 강제 생성
        PoliceStationMarker station = PoliceStationMarker.builder()
                .name("테스트파출소")
                .address("테스트 주소")
                .latitude(37.5665)         // 🌟 NOT NULL 에러 방지용 가짜 위도
                .longitude(126.9780)        // 🌟 NOT NULL 에러 방지용 가짜 경도
                .location(dummyLocation)    // 🌟 NOT NULL 에러 방지용 가짜 공간 데이터
                .build();

        testStationId = policeStationMarkerRepository.save(station).getId();
    }

    @Test
    @DisplayName("Kafka 배치 전송 및 DB Batch Insert 쿼리 확인 테스트")
    void testKafkaBatchInsertFlow() throws InterruptedException {
        // given: 5개의 가짜 분실물 데이터 생성 (프로듀서 역할 흉내내기)
        System.out.println("======== [1. 프로듀서: 카프카로 5개 데이터 전송 시작] ========");
        List<PoliceItemKafkaDto> dummyDtos = List.of(
                createDummyDto("ATC001", testStationId),
                createDummyDto("ATC002", testStationId),
                createDummyDto("ATC003", testStationId),
                createDummyDto("ATC004", testStationId),
                createDummyDto("ATC005", testStationId)
        );

        // when: 카프카 토픽으로 데이터 쏘기
        for (PoliceItemKafkaDto dto : dummyDtos) {
            kafkaTemplate.send("police-data-topic", dto);
        }
        System.out.println("======== [2. 프로듀서: 카프카 전송 완료] ========");

        // 🌟 컨슈머(PoliceDataKafkaConsumer)가 카프카에서 데이터를 읽어가고
        // DB에 저장할 때까지 약 3초 정도 기다려줍니다. (비동기 처리 대기)
        Thread.sleep(3000);

        // then: DB에 5개가 잘 저장되었는지 검증
        System.out.println("======== [4. 검증: DB 저장 결과 확인] ========");
        long count = policeLostItemRepository.count();
        assertThat(count).isEqualTo(5);
        System.out.println("DB에 저장된 데이터 개수: " + count);
    }

    private PoliceItemKafkaDto createDummyDto(String id, Long stationId) {
        return PoliceItemKafkaDto.builder()
                .atcId(id)
                .prdtNm("테스트 지갑 " + id)
                .fdSbjt("주웠습니다")
                .categoryName("지갑")
                .fdFilePathImg("http://test.com/img.jpg")
                .fdYmd("2023-10-24")
                .clrNm("검정")
                .policeStationId(stationId)
                .build();
    }
}