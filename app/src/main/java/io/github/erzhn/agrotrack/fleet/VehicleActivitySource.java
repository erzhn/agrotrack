package io.github.erzhn.agrotrack.fleet;

import java.util.Map;

/**
 * Откуда учёт техники узнаёт, что делает машина. Интерфейс лежит здесь, а реализация в telemetry:
 * telemetry уже зависит от fleet, и обратная зависимость замкнула бы пакеты в кольцо.
 */
public interface VehicleActivitySource {

    /** Ключ: номер машины. Машин, от которых данных ещё не было, здесь нет. */
    Map<Long, VehicleActivity> findAll();
}
