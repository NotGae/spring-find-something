package com.notgae.findsomething.marker.dtos;

public interface MarkerSummaryProjection {
    Long getId();
    Double getLatitude();
    Double getLongitude();
    String getName();
    String getTel();
    String getLastSyncedAt();
    String getType();
    String getCategory();
}
