-- Fatia 5 (DEC-RH-104, DEC-RH-111).
--
-- task: peça do núcleo. Uma pendência com responsável (pessoa ou papel), prazo, origem (módulo + entidade), estado e
-- evidência. Primeiro uso: o registro da admissão (o RH envia ao contador e anexa o recibo). Desenhada para servir
-- depois ao Primeiro dia, à avaliação, ao Acessos, ao TI e aos Chamados.
create table task (
    id uuid not null,
    company_id uuid not null references company (id),
    kind varchar(40) not null check (kind in ('ADMISSION_REGISTRATION')),
    title varchar(200) not null check (length(trim(title)) > 0),
    -- responsável: um papel (todos daquele papel veem) ou uma pessoa
    assignee_role varchar(20) check (assignee_role in ('ADMIN', 'HR', 'MANAGER', 'MEMBER')),
    assignee_membership_id uuid,
    due_date date,
    source_module varchar(30) not null,
    source_type varchar(40) not null,
    source_id uuid not null,
    status varchar(20) not null check (status in ('OPEN', 'DONE', 'CANCELLED')),
    evidence_file_id uuid,
    completed_by_membership_id uuid,
    completed_at timestamptz,
    created_by_membership_id uuid not null,
    created_at timestamptz not null,
    primary key (id),
    unique (id, company_id),
    foreign key (assignee_membership_id, company_id) references membership (id, company_id),
    foreign key (evidence_file_id, company_id) references stored_file (id, company_id),
    foreign key (completed_by_membership_id, company_id) references membership (id, company_id),
    foreign key (created_by_membership_id, company_id) references membership (id, company_id),
    check (assignee_role is not null or assignee_membership_id is not null),
    check (status <> 'DONE' or completed_at is not null)
);
-- No máximo uma tarefa aberta de cada tipo por origem.
create unique index ux_task_open_per_source on task (company_id, source_type, source_id, kind) where status = 'OPEN';
create index ix_task_company_status on task (company_id, status, due_date);

alter table task enable row level security;
alter table task force row level security;
create policy task_company_isolation on task
    using (company_id = nullif(current_setting('app.current_company_id', true), '')::uuid);

-- Exame admissional (NR-7): agenda e resultado. O ASO em si é o item da admissão (a pessoa ou o RH anexam); o RH
-- registra apto/inapto aqui. Sem apto, ninguém assina (DEC-RH-99).
create table admission_medical_exam (
    id uuid not null,
    company_id uuid not null references company (id),
    admission_id uuid not null,
    clinic varchar(150),
    scheduled_at timestamptz,
    result varchar(10) check (result in ('FIT', 'UNFIT')),
    notes varchar(1000),
    result_by_membership_id uuid,
    result_at timestamptz,
    updated_at timestamptz not null,
    primary key (id),
    unique (id, company_id),
    unique (admission_id),
    foreign key (admission_id, company_id) references admission (id, company_id),
    foreign key (result_by_membership_id, company_id) references membership (id, company_id),
    check (result is null or result_at is not null)
);

alter table admission_medical_exam enable row level security;
alter table admission_medical_exam force row level security;
create policy admission_medical_exam_company_isolation on admission_medical_exam
    using (company_id = nullif(current_setting('app.current_company_id', true), '')::uuid);
