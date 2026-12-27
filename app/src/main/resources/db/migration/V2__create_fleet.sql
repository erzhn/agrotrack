create table vehicles (
    id              bigint generated always as identity primary key,
    name            varchar(100) not null,
    type            varchar(20)  not null,
    plate_number    varchar(20)  not null,
    speed_limit_kmh integer      not null,
    archived        boolean      not null default false,
    created_at      timestamptz  not null default now(),
    constraint vehicles_plate_number_unique unique (plate_number),
    constraint vehicles_type_known check (type in ('TRACTOR', 'COMBINE', 'SPRAYER', 'TRUCK')),
    constraint vehicles_speed_limit_range check (speed_limit_kmh between 5 and 120)
);

create table trackers (
    id            bigint generated always as identity primary key,
    serial_number varchar(50) not null,
    vehicle_id    bigint references vehicles (id),
    -- Открытая часть ключа: по ней находим трекер.
    key_id        varchar(32) not null,
    -- SHA-256 от секретной части. Самого ключа в базе нет.
    key_hash      varchar(64) not null,
    active        boolean     not null default true,
    created_at    timestamptz not null default now(),
    constraint trackers_serial_number_unique unique (serial_number),
    constraint trackers_key_id_unique unique (key_id),
    -- У машины не больше одного трекера. Несколько пустых значений разрешены.
    constraint trackers_vehicle_unique unique (vehicle_id)
);
