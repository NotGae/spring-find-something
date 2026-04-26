package com.notgae.findsomething.dtos;

import java.util.List;

public record SliceResponse<T>(
        List<T> content,
        boolean hasNext
) {
}