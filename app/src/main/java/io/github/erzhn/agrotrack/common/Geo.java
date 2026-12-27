package io.github.erzhn.agrotrack.common;

/** Расчёты на поверхности Земли. */
public final class Geo {

    private static final double EARTH_RADIUS_METERS = 6_371_000;

    private Geo() {
    }

    /** Расстояние по формуле гаверсинусов: Земля считается шаром, ошибка до 0,5%. */
    public static double distanceMeters(double lat1, double lon1, double lat2, double lon2) {
        double halfLat = Math.toRadians(lat2 - lat1) / 2;
        double halfLon = Math.toRadians(lon2 - lon1) / 2;
        double a = Math.pow(Math.sin(halfLat), 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) * Math.pow(Math.sin(halfLon), 2);
        return 2 * EARTH_RADIUS_METERS * Math.asin(Math.min(1, Math.sqrt(a)));
    }
}
