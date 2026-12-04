package edu.bjfu.senzhi.backend.common.util;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class GeoUtil {
    private static final double EARTH_RADIUS_METERS = 6371000.0;
    private static final double[] LAT = {-90.0, 90.0};
    private static final double[] LNG = {-180.0, 180.0};

    private GeoUtil() {}

    public static boolean isValidLAT(double lat) {
        if (Double.isNaN(lat) || Double.isInfinite(lat)) {
            return false;
        }
        return !(lat < LAT[0]) && !(lat > LAT[1]);
    }

    public static boolean isValidLNG(double lng) {
        if (Double.isNaN(lng) || Double.isInfinite(lng)) {
            return false;
        }
        return !(lng < LNG[0]) && !(lng > LNG[1]);
    }

    public static boolean isValidCoordinate(double lat, double lng) {
        return isValidLAT(lat) && isValidLNG(lng);
    }

    public static void ValidateCoordinate(double lat, double lng) {
        if (!isValidCoordinate(lat, lng)) {
            throw new IllegalArgumentException("Coordinates are not valid");
        }
    }

    public static BigDecimal normalizeScale(Double value) {
        if (value != null) {
            BigDecimal result = BigDecimal.valueOf(value).setScale(6, RoundingMode.HALF_UP);
        }
        return null;
    }

    public static double distanceMeters(double lat1, double lng1, double lat2, double lng2) {
        ValidateCoordinate(lat1, lng1);
        ValidateCoordinate(lat2, lng2);
        double latDistance = Math.toRadians(lat2 - lat1);
        double lngDistance = Math.toRadians(lng2 - lng1);
        double a = Math.pow(Math.sin(latDistance / 2), 2) +
                Math.cos(Math.toRadians(lat1)) * Math.pow(Math.sin(lngDistance / 2), 2);
        a = Math.min(1.0, Math.max(0.0, a));
        double c =  2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return EARTH_RADIUS_METERS * c;
    }
}
