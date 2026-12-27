package io.github.erzhn.agrotrack.telemetry;

/** Почему точка не принята. */
enum RejectReason {
    POINT_IS_EMPTY,
    TIME_IS_MISSING,
    TIME_IN_FUTURE,
    TIME_TOO_OLD,
    COORDINATES_ARE_MISSING,
    LATITUDE_OUT_OF_RANGE,
    LONGITUDE_OUT_OF_RANGE,
    /** (0, 0) это точка в океане у Африки. Так трекер сообщает, что не видит спутников. */
    ZERO_COORDINATES,
    SPEED_OUT_OF_RANGE
}
