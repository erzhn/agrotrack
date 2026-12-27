create table users (
    id            bigint generated always as identity primary key,
    login         varchar(50)  not null,
    password_hash varchar(100) not null,
    role          varchar(20)  not null,
    enabled       boolean      not null default true,
    created_at    timestamptz  not null default now(),
    constraint users_login_unique unique (login),
    constraint users_login_lowercase check (login = lower(login)),
    constraint users_role_known check (role in ('ADMIN', 'DISPATCHER'))
);
