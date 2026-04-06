package com.notgae.findsomething.external.policeExternal.dtos;

public interface PoliceStationWithDistance {
    Long getId();
    String getName();
    String getType();
    String getAddress();
    String getTel();
    Double getLatitude();
    Double getLongitude();
    Double getDistance();
}