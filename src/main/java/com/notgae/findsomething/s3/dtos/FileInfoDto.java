package com.notgae.findsomething.s3.dtos;

import com.notgae.findsomething.s3.ImageType;

public record FileInfoDto (
    String filename,
    ImageType imageType
){}
