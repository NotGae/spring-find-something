package com.notgae.findsomething.external.policeExternal.services;

import com.notgae.findsomething.marker.repository.PoliceLostItemRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;
import org.springframework.util.StopWatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

// 🚨 주의: 실제 DB에 반영하기 위해 @Transactional을 붙이지 않습니다!
@SpringBootTest
@TestPropertySource(properties = {
        "spring.jpa.properties.hibernate.show_sql=false",
        "spring.jpa.properties.hibernate.format_sql=false",
        "logging.level.org.hibernate.SQL=error"
})
public class PoliceItemSyncSchedulerTest {

    @Autowired
    private PoliceItemSyncScheduler policeItemSyncScheduler;

    @Autowired
    private PoliceLostItemRepository policeLostItemRepository;

    @Test
    @DisplayName("경찰서 분실물 멀티스레드 수집 및 Kafka 전송 성능 테스트")
    void testSyncPoliceItemsPerformance() throws InterruptedException {
        // given
        long beforeCount = policeLostItemRepository.count();
        System.out.println("==================================================");
        System.out.println("[동기화 전] DB에 저장된 분실물 개수: " + beforeCount + "개");

        StopWatch stopWatch = new StopWatch();

        // when - 예외(트랜잭션 충돌 등)가 발생하지 않는지 검증
        assertDoesNotThrow(() -> {
            stopWatch.start("API Fetch & Kafka Produce");
            // 5개의 멀티스레드로 동작하는 스케줄러 실행
            policeItemSyncScheduler.syncPoliceItems();
            stopWatch.stop();
        });

        // 🌟 최종 수정: getTaskInfo() 배열의 첫 번째(이자 마지막) 요소를 가져옵니다.
        long executionTimeMillis = TimeUnit.NANOSECONDS.toMillis(stopWatch.getTaskInfo()[0].getTimeNanos());
        System.out.println("✅ API 조회 및 Kafka 전송 완료 시간: " + executionTimeMillis + "ms");

        // then
        // 스케줄러는 Kafka에 전송만 하므로, 실제 컨슈머가 DB에 INSERT 할 시간을 기다려줍니다.
        System.out.println("⏳ Kafka 컨슈머가 DB에 저장하는 중... (10초 대기)");
        Thread.sleep(10000); // 데이터 양이 많다면 20000(20초) 등으로 늘려서 확인하세요.

        long afterCount = policeLostItemRepository.count();
        System.out.println("[동기화 후] DB에 저장된 분실물 개수: " + afterCount + "개");
        System.out.println("📈 새로 추가된 데이터 개수: " + (afterCount - beforeCount) + "개");
        System.out.println("==================================================");
    }

    @Test
    @DisplayName("1년 지난 오래된 분실물 삭제 성능 테스트")
    void testCleanupPerformance() {
        // given
        System.out.println("==================================================");
        long beforeCount = policeLostItemRepository.count();
        System.out.println("[삭제 전] DB 데이터 개수: " + beforeCount + "개");

        StopWatch stopWatch = new StopWatch();

        // when
        assertDoesNotThrow(() -> {
            stopWatch.start("DB Delete Old Items");
            policeItemSyncScheduler.cleanupOldPoliceItems();
            stopWatch.stop();
        });

        // then
        // 🌟 최종 수정: getTaskInfo() 배열의 첫 번째(이자 마지막) 요소를 가져옵니다.
        long executionTimeMillis = TimeUnit.NANOSECONDS.toMillis(stopWatch.getTaskInfo()[0].getTimeNanos());
        long afterCount = policeLostItemRepository.count();

        System.out.println("✅ 오래된 데이터 삭제 소요 시간: " + executionTimeMillis + "ms");
        System.out.println("[삭제 후] DB 데이터 개수: " + afterCount + "개");
        System.out.println("🗑️ 삭제된 데이터 개수: " + (beforeCount - afterCount) + "개");
        System.out.println("==================================================");
    }
}