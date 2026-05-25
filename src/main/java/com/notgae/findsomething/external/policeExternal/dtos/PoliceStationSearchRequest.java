package com.notgae.findsomething.external.policeExternal.dtos;

public record PoliceStationSearchRequest(
        Integer page,
        Integer size,
        double latitude,
        double longitude,
        String keyword,
        Integer radius
) {
    public PoliceStationSearchRequest {
        page = (page != null) ? page : 0;
        size = (size != null) ? size : 10;
    }

    public double getSafeRadius() {
        if (radius == null || radius <= 0) return 3000.0;
        if (radius < 500) return 500.0;
        if (radius > 20000) return 20000.0;
        return radius.doubleValue();
    }
}