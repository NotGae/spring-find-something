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

        if (!rateLimiterService.isAllowedToRequestPresignedUrl(auth.getId())) {
            throw new IllegalStateException("하루 업로드 요청 횟수를 초과했습니다.");
        }

        String key = s3Service.generateKey(request.getImageType(), request.getFilename());
        String presignedUrl = s3Service.createPresignedUrl(key);
        return ResponseEntity.ok(presignedUrl);
    }
    @PostMapping("/presigned-url/multiple")
    public ResponseEntity<List<MultiFilesResponseDto>> getURLs(@RequestBody MultiFilesRequestDto requestDto,
                                                               @AuthenticationPrincipal MemberDetails auth) {

        if (!rateLimiterService.isAllowedToRequestPresignedUrl(auth.getId())) {
            throw new IllegalStateException("하루 업로드 요청 횟수를 초과했습니다.");
        }

        List<MultiFilesResponseDto> result = requestDto.getFiles().stream()
                .map(dto -> {
                    String key = s3Service.generateKey(dto.getImageType(), dto.getFilename());
                    String url = s3Service.createPresignedUrl(key);
                    return MultiFilesResponseDto.of(dto.getFilename(), url);
                })
                .toList();
        return ResponseEntity.ok(result);
    }
}
