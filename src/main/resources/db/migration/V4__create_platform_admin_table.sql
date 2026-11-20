create table platform_admin (
    id uuid primary key,
    person_id uuid not null unique references person (id),
    granted_by uuid not null references person (id),
    granted_at timestamptz not null,
    revoked_at timestamptz
);
