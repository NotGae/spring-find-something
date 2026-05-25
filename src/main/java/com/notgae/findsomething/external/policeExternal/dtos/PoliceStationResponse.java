package com.notgae.findsomething.external.policeExternal.dtos;

import lombok.Builder;

@Builder
public record PoliceStationResponse(
        Long id,
        String name,
        String type,
        String address,
        String tel,
        double latitude,
        double longitude,
        Double distance
) {
}