-- department_manager tem ciclo de vida (assigned_at/unassigned_at, ver DECISOES-TECNICAS.md): a mesma dupla
-- departamento+gerente pode ser atribuída, encerrada e atribuída de novo depois, então o par
-- (department_id, membership_id) não pode ser a chave primária — vira um id próprio, com no máximo uma
-- atribuição ativa (unassigned_at nulo) por par, garantida pelo índice único parcial abaixo.
create table department_manager (
    id uuid primary key,
    department_id uuid not null,
    membership_id uuid not null,
    company_id uuid not null references company (id),
    assigned_at timestamptz not null,
    unassigned_at timestamptz,
    -- RI-12: departamento e gerente são da mesma empresa.
    foreign key (department_id, company_id) references department (id, company_id),
    foreign key (membership_id, company_id) references membership (id, company_id)
);

create unique index ux_department_manager_active
    on department_manager (department_id, membership_id)
    where unassigned_at is null;

create index ix_department_manager_membership on department_manager (membership_id);

alter table department_manager enable row level security;
alter table department_manager force row level security;

create policy department_manager_company_isolation on department_manager
    using (company_id = nullif(current_setting('app.current_company_id', true), '')::uuid);
