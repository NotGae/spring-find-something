package com.notgae.findsomething.s3.ResponseDtos;

import lombok.Builder;

@Builder
public record MultiFilesResponseDto(
        String filename,
        String url
) {
    public static MultiFilesResponseDto of(String filename, String url) {
        return new MultiFilesResponseDto(filename, url);
    }
}