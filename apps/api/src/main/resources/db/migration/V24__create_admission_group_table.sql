-- Turma (DEC-RH-101): várias admissões contratadas de uma vez. Cada pessoa tem a sua admissão e o seu caminho; a
-- turma só as amarra (mesmo combo, mesma data de início padrão). Ações em grupo e a visão em matriz vêm na fatia 7.
create table admission_group (
    id uuid not null,
    company_id uuid not null references company (id),
    name varchar(120) not null check (length(trim(name)) > 0),
    employment_type varchar(20) not null
        check (employment_type in ('CLT', 'CLT_TRIAL', 'CLT_FIXED_TERM', 'APPRENTICE', 'INTERN', 'TEMPORARY',
                                   'CONTRACTOR')),
    start_date date not null,
    created_by_membership_id uuid not null,
    created_at timestamptz not null,
    primary key (id),
    unique (id, company_id),
    foreign key (created_by_membership_id, company_id) references membership (id, company_id)
);

alter table admission_group enable row level security;
alter table admission_group force row level security;
create policy admission_group_company_isolation on admission_group
    using (company_id = nullif(current_setting('app.current_company_id', true), '')::uuid);

alter table admission add column group_id uuid;
alter table admission add constraint fk_admission_group
    foreign key (group_id, company_id) references admission_group (id, company_id);
create index ix_admission_group on admission (group_id) where group_id is not null;
