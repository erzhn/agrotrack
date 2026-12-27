package io.github.erzhn.agrotrack.simulator;

import java.util.ArrayList;
import java.util.List;

/** Замкнутый маршрут из прямых отрезков. Все места вымышленные. */
final class Route {

    /** Метров в одном градусе широты. */
    static final double METERS_PER_DEGREE = 111_195;

    record Waypoint(double lat, double lon) {
    }

    /** Место на маршруте и направление движения: 0 это север, 90 это восток. */
    record Place(double lat, double lon, double heading) {
    }

    private final List<Waypoint> points;
    private final double[] lengths;
    private final double total;

    private Route(List<Waypoint> points) {
        this.points = points;
        this.lengths = new double[points.size()];
        double sum = 0;
        for (int i = 0; i < points.size(); i++) {
            Waypoint from = points.get(i);
            Waypoint to = points.get((i + 1) % points.size());
            lengths[i] = Math.hypot(north(from, to), east(from, to));
            sum += lengths[i];
        }
        this.total = sum;
    }

    /** Обработка поля «змейкой»: проход, разворот, соседний проход обратно. */
    static Route field(double lat, double lon, double widthMeters, int passes, double stepMeters) {
        double width = widthMeters / (METERS_PER_DEGREE * Math.cos(Math.toRadians(lat)));
        List<Waypoint> points = new ArrayList<>();
        for (int pass = 0; pass < passes; pass++) {
            double passLat = lat + pass * stepMeters / METERS_PER_DEGREE;
            boolean toEast = pass % 2 == 0;
            points.add(new Waypoint(passLat, toEast ? lon : lon + width));
            points.add(new Waypoint(passLat, toEast ? lon + width : lon));
        }
        return new Route(points);
    }

    /** Дорога вокруг хозяйства прямоугольником. */
    static Route road(double lat, double lon, double widthMeters, double heightMeters) {
        double width = widthMeters / (METERS_PER_DEGREE * Math.cos(Math.toRadians(lat)));
        double height = heightMeters / METERS_PER_DEGREE;
        return new Route(List.of(new Waypoint(lat, lon), new Waypoint(lat, lon + width),
                new Waypoint(lat + height, lon + width), new Waypoint(lat + height, lon)));
    }

    double lengthMeters() {
        return total;
    }

    /** Где окажется машина, проехав столько метров. После конца маршрут начинается заново. */
    Place at(double meters) {
        double left = meters % total;
        int i = 0;
        while (i < lengths.length - 1 && left > lengths[i]) {
            left -= lengths[i];
            i++;
        }
        Waypoint from = points.get(i);
        Waypoint to = points.get((i + 1) % points.size());
        double share = lengths[i] == 0 ? 0 : left / lengths[i];
        double heading = (Math.toDegrees(Math.atan2(east(from, to), north(from, to))) + 360) % 360;
        return new Place(from.lat() + (to.lat() - from.lat()) * share,
                from.lon() + (to.lon() - from.lon()) * share, heading);
    }

    private static double north(Waypoint from, Waypoint to) {
        return (to.lat() - from.lat()) * METERS_PER_DEGREE;
    }

    private static double east(Waypoint from, Waypoint to) {
        return (to.lon() - from.lon()) * METERS_PER_DEGREE * Math.cos(Math.toRadians(from.lat()));
    }
}
