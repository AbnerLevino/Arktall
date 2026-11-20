create table person (
    id uuid primary key,
    email varchar(254) not null,
    password_hash varchar(255) not null,
    created_at timestamptz not null
);

-- RI-05: um e-mail, um login, sem diferenciar maiúsculas.
create unique index ux_person_email on person (lower(email));
