package com.skillswap.util;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** Date/time pattern shared by the whole console application. */
public final class DateUtil {
    public static final String PATTERN = "yyyy-MM-dd HH:mm";
    public static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern(PATTERN);

    private DateUtil() { }

    public static String format(LocalDateTime dateTime) {
        return dateTime == null ? "-" : dateTime.format(FORMAT);
    }
}
