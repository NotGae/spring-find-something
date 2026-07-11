package com.notgae.findsomething.s3.requestDtos;

import com.notgae.findsomething.s3.dtos.FileInfoDto;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@Schema(description = "복수 이미지 업로드 URL 발급 요청")
public record MultiFilesRequestDto(
    @Schema(description = "업로드할 파일 정보 목록")
    List<FileInfoDto> files
){
    public String getImageType() {
        if (getSize() == 0) {
            return null;
        }
        return this.files().get(0).imageType().name();
    }
    public int getSize() {
        return this.files == null ? 0 : this.files.size();
    }
}
