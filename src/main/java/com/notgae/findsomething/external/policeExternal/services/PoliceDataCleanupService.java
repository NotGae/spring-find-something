package com.notgae.findsomething.external.policeExternal.services;

import com.notgae.findsomething.marker.repository.PoliceLostItemRepository;
import com.notgae.findsomething.marker.service.PoliceItemsCacheService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Slf4j
@Service
@RequiredArgsConstructor
public class PoliceDataCleanupService {

    private final PoliceLostItemRepository policeLostItemRepository;
    private final PoliceItemsCacheService policeItemsCacheService;

    // 🌟 분리된 청소 전담 메서드 (트랜잭션 보장!)
    @Transactional
    public void cleanupOldData() {
        log.info("{}일 이상 경과된 분실물 데이터 삭제 시작", PoliceItemRetentionPolicy.RETENTION_DAYS);
        try {
            String thresholdDate = PoliceItemRetentionPolicy.thresholdDate()
                    .format(PoliceItemRetentionPolicy.ITEM_DATE_FORMATTER);
            long deletedCount = policeLostItemRepository.deleteByFdYmdBefore(thresholdDate);

            if (deletedCount > 0) {
                TransactionSynchronizationManager.registerSynchronization(
                        new TransactionSynchronization() {
                            @Override
                            public void afterCommit() {
                                policeItemsCacheService.evictAll();
                            }
                        }
                );
            }

            log.info("오래된 데이터 {}건 삭제 완료", deletedCount);
        } catch (Exception e) {
            log.error("오래된 데이터 삭제 중 오류 발생", e);
        }
    }
}
