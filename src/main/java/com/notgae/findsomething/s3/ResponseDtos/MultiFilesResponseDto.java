package com.notgae.findsomething.s3.ResponseDtos;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;

@Schema(description = "복수 이미지 Presigned URL 응답")
@Builder
public record MultiFilesResponseDto(
        @Schema(description = "원본 파일명", example = "wallet.png")
        String filename,
        @Schema(description = "S3 Presigned URL", example = "https://bucket.s3.ap-northeast-2.amazonaws.com/...")
        String url
) {
    public static MultiFilesResponseDto of(String filename, String url) {
        return new MultiFilesResponseDto(filename, url);
    }
}
