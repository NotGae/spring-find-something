package com.notgae.findsomething.s3.dtos;

import com.notgae.findsomething.s3.ImageType;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class FileInfoDto {
    private String filename;
    private ImageType imageType;
}
