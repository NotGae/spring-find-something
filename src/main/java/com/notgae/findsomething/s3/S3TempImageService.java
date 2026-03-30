package com.notgae.findsomething.s3;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class S3TempImageService {

    private final StringRedisTemplate redisTemplate;
    private static final String TEMP_IMAGE_KEY = "s3:temp_images";

    // 1. S3 업로드 직후 호출: Redis에 임시 이미지로 등록 (현재 시간을 Score로 저장)
    public void markAsTemp(String imageUrl) {
        long now = Instant.now().toEpochMilli();
        redisTemplate.opsForZSet().add(TEMP_IMAGE_KEY, imageUrl, now);
    }

    // 2. 리뷰/게시글 등록 성공 시 호출: Redis에서 삭제 (고아 이미지 아님!)
    public void markAsSaved(List<String> imageUrls) {
        if (imageUrls == null || imageUrls.isEmpty()) return;
        redisTemplate.opsForZSet().remove(TEMP_IMAGE_KEY, imageUrls.toArray());
    }

    // 3. 스케줄러용: 기준 시간(예: 24시간 전) 이전의 고아 이미지 URL 가져오기
    public Set<String> getOrphanImages(long beforeTimestamp) {
        return redisTemplate.opsForZSet().rangeByScore(TEMP_IMAGE_KEY, 0, beforeTimestamp);
    }

    // 4. 스케줄러용: 삭제 처리 완료 후 Redis에서 지우기
    public void removeTempImages(Set<String> imageUrls) {
        if (imageUrls == null || imageUrls.isEmpty()) return;
        redisTemplate.opsForZSet().remove(TEMP_IMAGE_KEY, imageUrls.toArray());
    }
}