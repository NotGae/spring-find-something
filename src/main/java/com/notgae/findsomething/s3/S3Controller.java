package com.notgae.findsomething.s3;

import com.notgae.findsomething.common.redis.RateLimiterService;
import com.notgae.findsomething.member.dtos.MemberDetails;
import com.notgae.findsomething.s3.ResponseDtos.MultiFilesResponseDto;
import com.notgae.findsomething.s3.dtos.FileInfoDto;
import com.notgae.findsomething.s3.requestDtos.MultiFilesRequestDto;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api")
@PreAuthorize("isAuthenticated()")
public class S3Controller {

    private final S3Service s3Service;
    private final RateLimiterService rateLimiterService;

    @PostMapping("/presigned-url")
    public ResponseEntity<String> getURL(@RequestBody FileInfoDto request,
                                         @AuthenticationPrincipal MemberDetails auth){

        RateLimiterService.Policy policy = "CHAT".equalsIgnoreCase(request.imageType().name())
                ? RateLimiterService.Policy.CHAT_IMAGE_UPLOAD
                : RateLimiterService.Policy.MARKER_IMAGE_UPLOAD;

        rateLimiterService.checkAllowed(policy, auth.getId().toString());

        String key = s3Service.generateKey(request.imageType(), request.filename());
        String presignedUrl = s3Service.createPresignedUrl(key);
        return ResponseEntity.ok(presignedUrl);
    }
    @PostMapping("/presigned-url/multiple")
    public ResponseEntity<List<MultiFilesResponseDto>> getURLs(@RequestBody MultiFilesRequestDto requestDto,
                                                               @AuthenticationPrincipal MemberDetails auth) {

        int fileCount = requestDto.getSize();
        if (fileCount == 0) return ResponseEntity.ok(List.of()); // 빈 배열 방어

        String imageType = requestDto.getImageType();
        RateLimiterService.Policy policy = "CHAT".equalsIgnoreCase(imageType)
                ? RateLimiterService.Policy.CHAT_IMAGE_UPLOAD
                : RateLimiterService.Policy.MARKER_IMAGE_UPLOAD;

        // 🌟 파일 개수(fileCount)만큼 한 번에 차감합니다!
        rateLimiterService.checkAllowed(policy, auth.getId().toString(), fileCount);

        List<MultiFilesResponseDto> result = requestDto.files().stream()
                .map(dto -> {
                    String key = s3Service.generateKey(dto.imageType(), dto.filename());
                    String url = s3Service.createPresignedUrl(key);
                    return MultiFilesResponseDto.of(dto.filename(), url);
                })
                .toList();
        return ResponseEntity.ok(result);
    }
}
