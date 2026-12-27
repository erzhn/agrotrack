create extension if not exists postgis;

-- Все точки со всех трекеров. Эта таблица растёт быстрее остальных.
create table position_points (
    tracker_id  bigint                not null references trackers (id),
    -- Когда машина была в этом месте.
    recorded_at timestamptz           not null,
    -- Хранится и в точке: трекер могут переставить, а старые точки должны остаться у прежней машины.
    vehicle_id  bigint                not null references vehicles (id),
    -- Когда точка дошла до сервера.
    received_at timestamptz           not null,
    -- В PostGIS сначала долгота, потом широта.
    location    geometry(Point, 4326) not null,
    speed_kmh   double precision,
    heading     double precision,
    -- У трекера не может быть двух точек на одно время: так повторная отправка не создаёт дубль.
    primary key (tracker_id, recorded_at)
);

-- Последнее положение, одна строка на машину.
create table vehicle_state (
    vehicle_id  bigint primary key references vehicles (id),
    recorded_at timestamptz           not null,
    -- Когда от машины в последний раз пришли данные, даже если это были старые точки.
    received_at timestamptz           not null,
    location    geometry(Point, 4326) not null,
    speed_kmh   double precision,
    heading     double precision
);
