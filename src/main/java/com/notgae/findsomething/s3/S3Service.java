package com.notgae.findsomething.s3;

import com.notgae.findsomething.s3.exceptions.PresignedUrlGenerationException;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.*;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.PutObjectPresignRequest;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class S3Service {

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("jpg", "jpeg", "png", "gif", "webp");

    private final S3Client s3Client;
    @Value("${spring.cloud.aws.s3.bucket}")
    private String bucket;
    private final S3Presigner s3Presigner;
    @Value("${aws.s3.product-url-prefix}")
    private String urlPrefix;

    private final S3TempImageService s3TempImageService;

    String createPresignedUrl(String key) {
        try {
            var putObjectRequest = PutObjectRequest.builder()
                    .bucket(bucket)
                    .key(key)
                    .build();
            var preSignRequest = PutObjectPresignRequest.builder()
                    .signatureDuration(Duration.ofMinutes(3))
                    .putObjectRequest(putObjectRequest)
                    .build();

            String presignedUrl = s3Presigner.presignPutObject(preSignRequest).url().toString();
            String expectedImageUrl = urlPrefix + key;
            s3TempImageService.markAsTemp(expectedImageUrl);

            return presignedUrl;
        } catch (Exception e) {
            throw new PresignedUrlGenerationException(e.getMessage(), e);
        }
    }
    public void deleteObject(String key) {
        var deleteObjectRequest = DeleteObjectRequest.builder()
                .bucket(bucket)
                .key(key)
                .build();
        s3Client.deleteObject(deleteObjectRequest);
    }
    public void deleteObjects(List<String> keys) {

        List<ObjectIdentifier> identifiers = keys.stream()
                .map(key -> ObjectIdentifier.builder().key(key).build())
                .collect(Collectors.toList());

        Delete delete = Delete.builder()
                .objects(identifiers)
                .build();

        DeleteObjectsRequest deleteObjectsRequest = DeleteObjectsRequest.builder()
                .bucket(bucket)
                .delete(delete)
                .build();

        s3Client.deleteObjects(deleteObjectsRequest);
    }

    public void deleteByUrl(String url) {
        String key = extractKeyFromUrl(url);
        deleteObject(key);
    }
    public void deleteByUrls(List<String> urls) {
        if (urls == null || urls.isEmpty()) {
            return;
        }
        List<String> keys = urls.stream()
                .map(this::extractKeyFromUrl)
                .collect(Collectors.toList());
        deleteObjects(keys);
    }
    public String generateKey(ImageType imageType, String originalFileName) {
        String ext = getExtension(originalFileName);
        if (!ALLOWED_EXTENSIONS.contains(ext.toLowerCase())) {
            throw new IllegalArgumentException("허용되지 않는 파일 형식입니다: " + ext);
        }

        String uuid = UUID.randomUUID().toString();
        return switch (imageType) {
            case ITEM_REGISTER_IMAGE -> "register/" + uuid + "." + ext;
            case PROFILE_IMAGE -> "profile/" + uuid + "." + ext;
            case CHAT_IMAGE -> "chat/" + uuid + "." + ext;
        };

    }
    public String extractKeyFromUrl(String url) {
        if (url.startsWith(urlPrefix)) {
            String key = url.substring(urlPrefix.length());
            // URL 디코딩: %20 → space, %EC.. → 한글
            return URLDecoder.decode(key, StandardCharsets.UTF_8);
        }
        throw new IllegalArgumentException("올바르지 않은 S3 URL: " + url);
    }

    // [추가] 확장자 추출 메서드
    private String getExtension(String fileName) {
        if (fileName == null || fileName.lastIndexOf('.') == -1) {
            throw new IllegalArgumentException("파일 확장자가 없습니다.");
        }
        return fileName.substring(fileName.lastIndexOf('.') + 1);
    }
}
