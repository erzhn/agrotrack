package io.github.erzhn.agrotrack.telemetry;

import java.time.Clock;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import io.github.erzhn.agrotrack.fleet.TrackerView;
import io.github.erzhn.agrotrack.telemetry.TelemetryRequest.PointRequest;
import io.github.erzhn.agrotrack.telemetry.TelemetryResponse.RejectedPoint;
import org.springframework.stereotype.Service;

/** Приём пачки: проверить точки и положить верные в очередь. С базой здесь не работаем. */
@Service
class TelemetryService {

    private final PointValidator validator;
    private final PointsPublisher publisher;
    private final Clock clock;

    TelemetryService(PointValidator validator, PointsPublisher publisher, Clock clock) {
        this.validator = validator;
        this.publisher = publisher;
        this.clock = clock;
    }

    TelemetryResponse accept(TrackerView tracker, List<PointRequest> requests) {
        List<Point> accepted = new ArrayList<>();
        List<RejectedPoint> rejected = new ArrayList<>();
        for (int i = 0; i < requests.size(); i++) {
            Optional<RejectReason> problem = validator.findProblem(requests.get(i));
            if (problem.isPresent()) {
                rejected.add(new RejectedPoint(i, problem.get()));
            } else {
                accepted.add(toPoint(requests.get(i)));
            }
        }
        if (!accepted.isEmpty()) {
            publisher.publish(new PointsMessage(tracker.id(), tracker.vehicleId(), clock.instant(), accepted));
        }
        return new TelemetryResponse(accepted.size(), rejected);
    }

    private static Point toPoint(PointRequest request) {
        // База хранит микросекунды, а Java наносекунды. Округляем сами, чтобы время везде совпадало.
        return new Point(request.recordedAt().truncatedTo(ChronoUnit.MILLIS),
                request.lat(), request.lon(), request.speedKmh(), request.heading());
    }
}
