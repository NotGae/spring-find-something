package com.notgae.findsomething.s3;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Set;

@Slf4j
@Component
@RequiredArgsConstructor
public class S3OrphanCleanupScheduler {

    private final S3TempImageService s3TempImageService;
    private final S3Service s3Service;

    // 매일 새벽 3시에 실행 (cron = "초 분 시 일 월 요일")
    @Scheduled(cron = "0 0 3 * * *")
    public void cleanUpOrphanImages() {
        log.info("🧹 S3 고아 이미지 청소 스케줄러 시작...");

        // 현재 시간으로부터 24시간 전의 타임스탬프 계산
        long before24Hours = Instant.now().minus(24, ChronoUnit.HOURS).toEpochMilli();

        // 24시간이 넘도록 DB에 등록되지 않은 임시 이미지 URL 목록 조회
        Set<String> orphanImages = s3TempImageService.getOrphanImages(before24Hours);

        if (orphanImages != null && !orphanImages.isEmpty()) {
            try {
                // 1. S3에서 실제 이미지 삭제
                s3Service.deleteByUrls(new ArrayList<>(orphanImages));

                // 2. S3 삭제가 성공하면 Redis 목록에서도 제거
                s3TempImageService.removeTempImages(orphanImages);

                log.info("✅ S3 고아 이미지 {}개 삭제 완료", orphanImages.size());
            } catch (Exception e) {
                log.error("❌ S3 고아 이미지 삭제 중 오류 발생: {}", e.getMessage());
            }
        } else {
            log.info("✨ 삭제할 고아 이미지가 없습니다.");
        }
    }
}