package com.notgae.findsomething.external.policeExternal.services;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

public final class PoliceItemRetentionPolicy {

    public static final int RETENTION_DAYS = 90;
    public static final ZoneId ZONE_ID = ZoneId.of("Asia/Seoul");
    public static final DateTimeFormatter API_DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMdd");
    public static final DateTimeFormatter ITEM_DATE_FORMATTER = DateTimeFormatter.ISO_LOCAL_DATE;

    private PoliceItemRetentionPolicy() {
    }

    public static LocalDate today() {
        return LocalDate.now(ZONE_ID);
    }

    public static LocalDate thresholdDate() {
        return today().minusDays(RETENTION_DAYS);
    }

    public static boolean isWithinRetention(String date) {
        if (date == null || date.isBlank()) {
            return false;
        }

        try {
            return !LocalDate.parse(date, ITEM_DATE_FORMATTER).isBefore(thresholdDate());
        } catch (DateTimeParseException e) {
            return false;
        }
    }
}
