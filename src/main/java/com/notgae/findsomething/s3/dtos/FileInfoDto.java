package com.notgae.findsomething.s3.dtos;

import com.notgae.findsomething.s3.ImageType;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "단일 이미지 업로드 URL 발급 요청")
public record FileInfoDto(
    @Schema(description = "업로드할 파일명", example = "wallet.png")
    String filename,
    @Schema(description = "이미지 사용 도메인", example = "MARKER")
    ImageType imageType
) {}
