package com.notgae.findsomething.external;

import com.notgae.findsomething.external.policeExternal.services.PoliceLostItemPersistenceService;
import com.notgae.findsomething.marker.dtos.PoliceItemKafkaDto;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class PoliceDataKafkaConsumer {

    private final PoliceLostItemPersistenceService policeLostItemPersistenceService;

    @Transactional
    @KafkaListener(
            topics = "police-data-topic",
            groupId = "police-batch-group",
            concurrency = "3")
    public void consumePoliceDataBatch(List<PoliceItemKafkaDto> dtos) {
        if (dtos == null || dtos.isEmpty()) {
            return;
        }

        log.info("{}개의 경찰청 분실물 데이터 수신. DB 동기화를 시작합니다.", dtos.size());

        try {
            int savedCount = policeLostItemPersistenceService.saveNewKafkaItems(dtos);
            if (savedCount == 0) {
                log.info("새로 추가할 분실물 데이터가 없습니다.");
                return;
            }

            log.info("{}건의 신규 분실물 정보를 DB에 저장했습니다.", savedCount);
        } catch (RuntimeException e) {
            log.error("경찰청 데이터 벌크 저장 중 오류 발생", e);
            throw e;
        }
    }
}
