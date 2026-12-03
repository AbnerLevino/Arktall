create table department (
    id uuid not null,
    company_id uuid not null references company (id),
    name varchar(150) not null,
    parent_department_id uuid,
    primary key (id),
    unique (id, company_id),
    -- RI-11: departamento pai é da mesma empresa (MATCH SIMPLE não checa quando a coluna é nula, ou seja,
    -- departamento raiz não é afetado).
    foreign key (parent_department_id, company_id) references department (id, company_id)
);

create index ix_department_company on department (company_id);

alter table department enable row level security;
alter table department force row level security;

create policy department_company_isolation on department
    using (company_id = nullif(current_setting('app.current_company_id', true), '')::uuid);
