create table membership (
    id uuid not null,
    person_id uuid not null references person (id),
    company_id uuid not null references company (id),
    type varchar(20) not null
        check (type in ('CANDIDATE', 'EMPLOYEE')),
    role varchar(20)
        check (role in ('MEMBER', 'MANAGER', 'HR', 'ADMIN')),
    department_id uuid,
    job_title varchar(150),
    start_date date,
    end_date date,
    end_reason varchar(30)
        check (end_reason in ('RESIGNATION', 'DISMISSAL_WITH_CAUSE', 'DISMISSAL_WITHOUT_CAUSE',
                               'RETIREMENT', 'CONTRACT_END', 'MUTUAL_AGREEMENT')),
    created_at timestamptz not null,
    updated_at timestamptz not null,
    primary key (id),
    unique (id, company_id),
    -- RI-11 (parte do vínculo): departamento do vínculo é da mesma empresa.
    foreign key (department_id, company_id) references department (id, company_id),
    -- RI-01: candidato não tem papel; funcionário tem papel e data de contratação.
    check (
        (type = 'CANDIDATE' and role is null)
        or (type = 'EMPLOYEE' and role is not null and start_date is not null)
    ),
    -- RI-02: motivo de desligamento só existe com data de desligamento.
    check (end_reason is null or end_date is not null),
    -- RI-03: o desligamento não é anterior à contratação.
    check (end_date is null or start_date is null or end_date >= start_date)
);

-- RI-04: no máximo um vínculo em aberto por pessoa e empresa.
create unique index ux_membership_open on membership (person_id, company_id) where end_date is null;

create index ix_membership_company on membership (company_id);

alter table membership enable row level security;
alter table membership force row level security;

create policy membership_company_isolation on membership
    using (company_id = nullif(current_setting('app.current_company_id', true), '')::uuid);

-- DEC-RH-54 (P-1): "os vínculos da própria pessoa", em todas as empresas, sem abrir o RLS de empresa.
-- A policy abaixo só libera linhas quando app.current_person_id está ligado — e quem liga é SÓ a função
-- my_memberships, que liga, lê e desliga na mesma chamada. Nenhum código Java escreve essa configuração (teste de
-- salvaguarda). SECURITY DEFINER não resolveria: o app é dono das tabelas, sem BYPASSRLS, e o FORCE aplica o RLS
-- ao dono também.
create policy membership_own_person on membership
    using (person_id = nullif(current_setting('app.current_person_id', true), '')::uuid);

create function my_memberships(p_person_id uuid)
    returns setof membership
    language plpgsql
    volatile
as $$
begin
    perform set_config('app.current_person_id', p_person_id::text, true);
    return query select m.* from membership m where m.person_id = p_person_id;
    perform set_config('app.current_person_id', '', true);
end;
$$;
