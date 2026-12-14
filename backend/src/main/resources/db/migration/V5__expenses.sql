-- Spending recorded by the traveller. Ownership follows the trip.
create table expenses (
    id         uuid primary key default uuidv7(),
    trip_id    uuid not null references trips (id) on delete cascade,
    category   text not null check (category in ('TRAVEL', 'STAY', 'FOOD', 'ACTIVITIES', 'OTHER')),
    label      text not null,
    amount     numeric(14, 2) not null check (amount > 0),
    spent_on   date not null,
    created_at timestamptz not null default now()
);

create index expenses_trip on expenses (trip_id, spent_on desc);
