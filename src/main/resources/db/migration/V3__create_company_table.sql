create table company (
    id uuid primary key,
    legal_name varchar(200) not null,
    trade_name varchar(200),
    tax_id varchar(18) not null,
    status varchar(20) not null default 'ACTIVE'
        check (status in ('ACTIVE', 'SUSPENDED', 'CANCELED')),
    created_at timestamptz not null,
    updated_at timestamptz not null
);

create unique index ux_company_tax_id on company (tax_id);
