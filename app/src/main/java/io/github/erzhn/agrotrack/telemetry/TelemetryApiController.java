package io.github.erzhn.agrotrack.telemetry;

import io.github.erzhn.agrotrack.fleet.TrackerView;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
class TelemetryApiController {

    private static final Logger log = LoggerFactory.getLogger(TelemetryApiController.class);

    private final TelemetryService telemetry;

    TelemetryApiController(TelemetryService telemetry) {
        this.telemetry = telemetry;
    }

    /** 202 означает «принято в работу»: в базе точки появятся чуть позже. */
    @PostMapping(TelemetrySecurityConfig.URL)
    ResponseEntity<Object> accept(@AuthenticationPrincipal TrackerView tracker,
            @Valid @RequestBody TelemetryRequest request) {
        if (!tracker.active()) {
            return forbidden("Трекер выключен");
        }
        if (tracker.vehicleId() == null) {
            return forbidden("Трекер не привязан к машине");
        }
        return ResponseEntity.accepted().body(telemetry.accept(tracker, request.points()));
    }

    @ExceptionHandler
    ResponseEntity<ProblemDetail> handleQueueUnavailable(QueueUnavailableException exception) {
        log.warn("Точки не приняты: {}", exception.getMessage(), exception.getCause());
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE,
                "Очередь недоступна, повторите позже");
        return ResponseEntity.status(problem.getStatus()).header(HttpHeaders.RETRY_AFTER, "10").body(problem);
    }

    private static ResponseEntity<Object> forbidden(String detail) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(ProblemDetail.forStatusAndDetail(HttpStatus.FORBIDDEN, detail));
    }
}
