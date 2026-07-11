package com.notgae.findsomething.s3;

import com.notgae.findsomething.common.redis.RateLimiterService;
import com.notgae.findsomething.member.dtos.MemberDetails;
import com.notgae.findsomething.s3.ResponseDtos.MultiFilesResponseDto;
import com.notgae.findsomething.s3.dtos.FileInfoDto;
import com.notgae.findsomething.s3.requestDtos.MultiFilesRequestDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "Images", description = "S3 Presigned URL 기반 이미지 업로드 준비 API")
@SecurityRequirement(name = "JWT")
@RestController
@RequiredArgsConstructor
@RequestMapping("/api")
@PreAuthorize("isAuthenticated()")
public class S3Controller {

    private final S3Service s3Service;
    private final RateLimiterService rateLimiterService;

    @Operation(summary = "단일 이미지 Presigned URL 발급", description = "채팅 또는 마커 이미지 업로드를 위한 S3 Presigned URL을 발급합니다.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Presigned URL 발급 성공",
                    content = @Content(schema = @Schema(implementation = String.class))),
            @ApiResponse(responseCode = "429", description = "이미지 업로드 요청 제한 초과", content = @Content)
    })
    @PostMapping("/presigned-url")
    public ResponseEntity<String> getURL(@RequestBody FileInfoDto request,
                                         @Parameter(hidden = true) @AuthenticationPrincipal MemberDetails auth) {

        RateLimiterService.Policy policy = "CHAT".equalsIgnoreCase(request.imageType().name())
                ? RateLimiterService.Policy.CHAT_IMAGE_UPLOAD
                : RateLimiterService.Policy.MARKER_IMAGE_UPLOAD;

        rateLimiterService.checkAllowed(policy, auth.getId().toString());

        String key = s3Service.generateKey(request.imageType(), request.filename());
        String presignedUrl = s3Service.createPresignedUrl(key);
        return ResponseEntity.ok(presignedUrl);
    }

    @Operation(summary = "복수 이미지 Presigned URL 발급", description = "여러 이미지 파일을 한 번에 업로드하기 위한 S3 Presigned URL 목록을 발급합니다.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Presigned URL 목록 발급 성공",
                    content = @Content(schema = @Schema(implementation = MultiFilesResponseDto.class))),
            @ApiResponse(responseCode = "429", description = "이미지 업로드 요청 제한 초과", content = @Content)
    })
    @PostMapping("/presigned-url/multiple")
    public ResponseEntity<List<MultiFilesResponseDto>> getURLs(@RequestBody MultiFilesRequestDto requestDto,
                                                               @Parameter(hidden = true) @AuthenticationPrincipal MemberDetails auth) {

        int fileCount = requestDto.getSize();
        if (fileCount == 0) return ResponseEntity.ok(List.of());

        String imageType = requestDto.getImageType();
        RateLimiterService.Policy policy = "CHAT".equalsIgnoreCase(imageType)
                ? RateLimiterService.Policy.CHAT_IMAGE_UPLOAD
                : RateLimiterService.Policy.MARKER_IMAGE_UPLOAD;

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
