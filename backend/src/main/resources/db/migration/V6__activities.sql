-- Plans the traveller writes by hand. Generated, versioned itineraries are a later phase.
create table activities (
    id         uuid primary key default uuidv7(),
    trip_id    uuid not null references trips (id) on delete cascade,
    day_number integer not null check (day_number between 1 and 31),
    start_time time,
    category   text not null check (category in ('TRAVEL', 'STAY', 'FOOD', 'ACTIVITIES', 'OTHER')),
    title      text not null,
    note       text,
    created_at timestamptz not null default now()
);

create index activities_trip on activities (trip_id, day_number);
