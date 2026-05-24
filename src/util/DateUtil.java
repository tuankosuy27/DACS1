package util;

import java.sql.Date;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

public class DateUtil {
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    public static String formatDate(Date date) {
        if (date == null) return "";
        return date.toLocalDate().format(FORMATTER);
    }

    public static String formatDate(java.util.Date date) {
        if (date == null) return "";
        return new java.sql.Date(date.getTime()).toLocalDate().format(FORMATTER);
    }

    public static LocalDate parseDate(String dateStr) {
        return LocalDate.parse(dateStr, FORMATTER);
    }
}