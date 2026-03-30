package com.notgae.findsomething.s3.requestDtos;

import com.notgae.findsomething.s3.dtos.FileInfoDto;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
public class MultiFilesRequestDto {
    List<FileInfoDto> files;
}
