package com.notgae.findsomething.external.policeExternal.services;

import com.notgae.findsomething.marker.repository.PoliceLostItemRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

@Slf4j
@Service
@RequiredArgsConstructor
public class PoliceDataCleanupService {

    private final PoliceLostItemRepository policeLostItemRepository;

    // 🌟 분리된 청소 전담 메서드 (트랜잭션 보장!)
    @Transactional
    public void cleanupOldData() {
        log.info("1년 이상 경과된 분실물 데이터 삭제 시작");
        try {
            LocalDate oneYearAgo = LocalDate.now().minusYears(1);
            String formattedDate = oneYearAgo.format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
            policeLostItemRepository.deleteByFdYmdBefore(formattedDate);
            log.info("오래된 데이터 삭제 완료");
        } catch (Exception e) {
            log.error("오래된 데이터 삭제 중 오류 발생", e);
        }
    }
}