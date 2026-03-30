package com.notgae.findsomething.s3.ResponseDtos;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class MultiFilesResponseDto {
    private String filename;
    private String url;

    private MultiFilesResponseDto() {}

    public static MultiFilesResponseDto of(String filename, String url) {
        MultiFilesResponseDto r = new MultiFilesResponseDto();
        r.setFilename(filename);
        r.setUrl(url);
        return r;
    }
}
