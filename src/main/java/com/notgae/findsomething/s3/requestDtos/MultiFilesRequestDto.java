package com.notgae.findsomething.s3.requestDtos;

import com.notgae.findsomething.s3.dtos.FileInfoDto;

import java.util.List;

public record MultiFilesRequestDto (
    List<FileInfoDto> files
){
    public String getImageType() {
        return this.files().get(0).imageType().name();
    }
    public int getSize() {
        return this.files().size();
    }
}
