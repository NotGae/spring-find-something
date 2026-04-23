package com.notgae.findsomething.marker.dtos;

import java.util.List;

public record SliceResponse<T>(
        List<T> content,
        boolean hasNext
) {
}