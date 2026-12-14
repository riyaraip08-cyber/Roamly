alter table activities
    add column place_id         text references places (id),
    add column duration_minutes integer check (duration_minutes between 5 and 720),
    add column generated        boolean not null default false;

-- What the traveller asked the planner for. Rates are their own assumptions, never looked-up prices.
create table plan_settings (
    trip_id        uuid primary key references trips (id) on delete cascade,
    pace           text not null check (pace in ('RELAXED', 'BALANCED', 'PACKED')),
    transport      text not null check (transport in ('WALK', 'PUBLIC', 'TAXI', 'SELF_DRIVE')),
    stay_type      text not null check (stay_type in ('HOSTEL', 'HOMESTAY', 'HOTEL', 'RESORT')),
    stay_rate      numeric(12, 2) check (stay_rate >= 0),
    food_rate      numeric(12, 2) check (food_rate >= 0),
    transport_rate numeric(12, 2) check (transport_rate >= 0)
);
