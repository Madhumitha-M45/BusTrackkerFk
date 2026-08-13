package service;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.util.Locale;

public class ETACalculator {

    private static final double DEFAULT_SPEED = 30.0;

    private static final DateTimeFormatter AM_PM_FORMATTER =
            DateTimeFormatter.ofPattern("hh:mm a", Locale.ENGLISH);

    /*
     * Supported timestamp examples:
     *
     * 2026-08-13 16:42
     * 2026-08-13 16:42:18
     * 2026-8-13 16:42
     * 2026-8-13T16:42
     * 2026-8-13T16:42:18
     */
    private static final DateTimeFormatter FLEXIBLE_TIMESTAMP_FORMATTER =
            new DateTimeFormatterBuilder()
                    .appendPattern("yyyy-M-d")
                    .optionalStart()
                    .appendPattern("'T'")
                    .optionalEnd()
                    .optionalStart()
                    .appendPattern(" ")
                    .optionalEnd()
                    .appendPattern("H:m")
                    .optionalStart()
                    .appendPattern(":s")
                    .optionalEnd()
                    .toFormatter(Locale.ENGLISH);

    private static final DateTimeFormatter TWENTY_FOUR_HOUR_FORMATTER =
            DateTimeFormatter.ofPattern("H:mm", Locale.ENGLISH);

    private ETACalculator() {
        // Prevent object creation
    }

    // =========================================================
    // ROUND DISTANCE
    // =========================================================

    public static double roundDistance(double distance) {

        return Math.round(distance * 10.0) / 10.0;
    }

    // =========================================================
    // CALCULATE ETA IN MINUTES
    // =========================================================

    public static long calculateETAMinutes(
            double distanceKm,
            double speedKmPerHour) {

        if (distanceKm <= 0) {
            return 0;
        }

        double effectiveSpeed = speedKmPerHour;

        // Use default speed when bus speed is invalid.
        if (effectiveSpeed <= 0) {
            effectiveSpeed = DEFAULT_SPEED;
        }

        double timeInMinutes =
                (distanceKm / effectiveSpeed) * 60.0;

        long minutes = Math.round(timeInMinutes);

        return Math.max(1, minutes);
    }

    // =========================================================
    // FORMAT ETA
    // =========================================================

    public static String formatETAString(long minutes) {

        if (minutes <= 0) {
            return "Arrived";
        }

        if (minutes < 60) {
            return minutes + " mins";
        }

        long hours = minutes / 60;
        long remainingMinutes = minutes % 60;

        if (remainingMinutes == 0) {
            return hours + (hours == 1 ? " hr" : " hrs");
        }

        return hours
                + (hours == 1 ? " hr " : " hrs ")
                + remainingMinutes
                + " mins";
    }

    // =========================================================
    // FORMAT TIME INTO 12-HOUR FORMAT
    // =========================================================

    public static String format12HourTime(String timeStr) {

        if (timeStr == null || timeStr.trim().isEmpty()) {
            return "12:00 PM";
        }

        String cleanTime = timeStr.trim();

        try {

            // -------------------------------------------------
            // AM/PM format
            // Example: 04:42 PM
            // -------------------------------------------------

            try {
                LocalTime time = LocalTime.parse(
                        cleanTime,
                        AM_PM_FORMATTER
                );

                return time.format(AM_PM_FORMATTER);

            } catch (Exception ignored) {
            }

            // -------------------------------------------------
            // Full date-time
            // Example:
            // 2026-08-13 16:42:18
            // 2026-08-13T16:42:18
            // -------------------------------------------------

            if (cleanTime.contains("-")) {

                LocalDateTime dateTime =
                        LocalDateTime.parse(
                                cleanTime,
                                FLEXIBLE_TIMESTAMP_FORMATTER
                        );

                return dateTime
                        .toLocalTime()
                        .format(AM_PM_FORMATTER);
            }

            // -------------------------------------------------
            // Remove milliseconds
            // Example:
            // 16:42:18.123
            // ->
            // 16:42:18
            // -------------------------------------------------

            if (cleanTime.contains(".")) {

                cleanTime =
                        cleanTime.substring(
                                0,
                                cleanTime.indexOf(".")
                        );
            }

            // -------------------------------------------------
            // HH:mm:ss
            // -------------------------------------------------

            try {

                LocalTime time =
                        LocalTime.parse(cleanTime);

                return time.format(AM_PM_FORMATTER);

            } catch (Exception ignored) {
            }

            // -------------------------------------------------
            // HH:mm
            // -------------------------------------------------

            LocalTime time =
                    LocalTime.parse(
                            cleanTime,
                            TWENTY_FOUR_HOUR_FORMATTER
                    );

            return time.format(AM_PM_FORMATTER);

        } catch (Exception e) {

            return timeStr;
        }
    }

    // =========================================================
    // CALCULATE ARRIVAL TIME
    // =========================================================

    public static String calculateArrivalTime(
            String lastUpdatedTimestamp,
            long etaMinutes) {

        if (lastUpdatedTimestamp == null ||
                lastUpdatedTimestamp.trim().isEmpty()) {

            return "12:00 PM";
        }

        String cleanTimestamp =
                lastUpdatedTimestamp.trim();

        try {

            LocalTime baseTime;

            // -------------------------------------------------
            // 1. AM/PM
            // Example:
            // 04:42 PM
            // -------------------------------------------------

            try {

                baseTime =
                        LocalTime.parse(
                                cleanTimestamp,
                                AM_PM_FORMATTER
                        );

            } catch (Exception ignored) {

                // -------------------------------------------------
                // 2. Date + time
                //
                // 2026-08-13 16:42:18
                // 2026-08-13T16:42:18
                // -------------------------------------------------

                if (cleanTimestamp.contains("-")) {

                    LocalDateTime dateTime =
                            LocalDateTime.parse(
                                    cleanTimestamp,
                                    FLEXIBLE_TIMESTAMP_FORMATTER
                            );

                    baseTime =
                            dateTime.toLocalTime();

                } else {

                    // -------------------------------------------------
                    // Remove milliseconds
                    // -------------------------------------------------

                    if (cleanTimestamp.contains(".")) {

                        cleanTimestamp =
                                cleanTimestamp.substring(
                                        0,
                                        cleanTimestamp.indexOf(".")
                                );
                    }

                    // -------------------------------------------------
                    // 3. HH:mm:ss
                    // -------------------------------------------------

                    try {

                        baseTime =
                                LocalTime.parse(
                                        cleanTimestamp
                                );

                    } catch (Exception ex) {

                        // -------------------------------------------------
                        // 4. HH:mm
                        // -------------------------------------------------

                        baseTime =
                                LocalTime.parse(
                                        cleanTimestamp,
                                        TWENTY_FOUR_HOUR_FORMATTER
                                );
                    }
                }
            }

            long safeMinutes =
                    Math.max(0, etaMinutes);

            LocalTime arrivalTime =
                    baseTime.plusMinutes(safeMinutes);

            return arrivalTime.format(
                    AM_PM_FORMATTER
            );

        } catch (Exception e) {

            return "12:00 PM";
        }
    }
}