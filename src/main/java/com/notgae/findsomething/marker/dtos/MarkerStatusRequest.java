package com.notgae.findsomething.marker.dtos;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "마커 상태 변경 요청")
public record MarkerStatusRequest(
        @Schema(description = "변경할 마커 상태", example = "RESOLVED")
        String status
) {
}
