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
//    @PreAuthorize("isAuthenticated()")
//    @PostMapping("/presigned-url/delete")
//    public ResponseEntity<String> getDeleteURL(@RequestBody Map<String, Long> body,
//                                               @AuthenticationPrincipal MemberDetails auth){
//        try {
//            Long imageId = body.get("imageId");
//            ProductImage img = productImageService.findByImageId(imageId);
//
//            if(!img.getProduct().getMember().getId().equals(auth.getId())) {
//                throw new AccessDeniedException("삭제 권한이 없습니다.");
//            }
//            String objectKey = s3Service.extractKeyFromUrl(img.getImageUrl());
//            s3Service.deleteObject(objectKey);
//
//            return ResponseEntity.ok("deleted " + imageId);
//        } catch (AccessDeniedException e) {
//            return ResponseEntity.status(400).body(e.getMessage());
//        } catch (Exception e) {
//            return ResponseEntity.status(500).body("삭제 URL 발급 실패");
//        }
//    }
}
