-- Passo 0.8 (DEC-RH-53, v2 §8): condições de trabalho com vigência. Tipo de contrato, cargo, remuneração,
-- prazo e motivo de término moram aqui, não no vínculo. Mudança de contrato fecha a vigência anterior na véspera e
-- abre outra no mesmo vínculo (RA-14) — histórico só de acréscimo.

-- btree_gist: permite misturar "=" (uuid) e "&&" (intervalo de datas) na mesma exclusão (RI-16).
-- É extensão "trusted" desde o Postgres 13: o dono do banco instala sem superusuário.
create extension if not exists btree_gist;

create table employment_contract (
    id uuid not null,
    company_id uuid not null references company (id),
    membership_id uuid not null,
    employment_type varchar(20) not null
        check (employment_type in ('CLT', 'CLT_TRIAL', 'CLT_FIXED_TERM', 'APPRENTICE', 'INTERN', 'TEMPORARY',
                                   'CONTRACTOR')),
    job_title varchar(150),
    salary_amount numeric(12, 2),
    weekly_hours numeric(4, 1),
    -- PJ: valor do contrato de prestação (não é salário — DEC-RH-52, cuidado com a pejotização).
    contract_value numeric(12, 2),
    -- Prazo combinado (experiência, prazo determinado, aprendiz, estágio, temporário; opcional no PJ).
    -- Diferente de valid_to, que é quando a vigência fechou de fato (pode ser antes do prazo).
    planned_end_date date,
    valid_from date not null,
    valid_to date,
    end_reason varchar(30)
        check (end_reason in ('RESIGNATION', 'DISMISSAL_WITH_CAUSE', 'DISMISSAL_WITHOUT_CAUSE', 'RETIREMENT',
                              'CONTRACT_END', 'MUTUAL_AGREEMENT', 'CONTRACT_CHANGE')),
    created_by_membership_id uuid,
    created_at timestamptz not null,
    primary key (id),
    unique (id, company_id),
    foreign key (membership_id, company_id) references membership (id, company_id),
    foreign key (created_by_membership_id, company_id) references membership (id, company_id),
    check (valid_to is null or valid_to >= valid_from),
    check (planned_end_date is null or planned_end_date >= valid_from),
    -- motivo só existe com vigência fechada, e vigência fechada sempre tem motivo
    check ((end_reason is null) = (valid_to is null)),
    -- RI-17: valores não negativos, jornada positiva
    check (salary_amount is null or salary_amount >= 0),
    check (contract_value is null or contract_value >= 0),
    check (weekly_hours is null or weekly_hours > 0),
    -- PJ não tem salário; os outros tipos não têm valor de contrato de prestação
    check (employment_type <> 'CONTRACTOR' or salary_amount is null),
    check (employment_type = 'CONTRACTOR' or contract_value is null),
    -- O que a lei fixa o sistema impõe: tipos com prazo exigem a data de fim combinada
    check (employment_type in ('CLT', 'CONTRACTOR') or planned_end_date is not null),
    -- Matriz motivo x tipo, PROVISÓRIA até a validação com contadores (docs/CONTRATOS-E-PROCESSOS-DP.md, P-6).
    -- RESIGNATION, DISMISSAL_WITHOUT_CAUSE e CONTRACT_CHANGE valem para todos os tipos.
    check (end_reason is distinct from 'DISMISSAL_WITH_CAUSE' or employment_type not in ('INTERN', 'CONTRACTOR')),
    check (end_reason is distinct from 'MUTUAL_AGREEMENT' or employment_type not in ('APPRENTICE', 'TEMPORARY')),
    check (end_reason is distinct from 'CONTRACT_END' or employment_type <> 'CLT'),
    check (end_reason is distinct from 'RETIREMENT' or employment_type = 'CLT'),
    -- RI-16: vigências do mesmo vínculo nunca se sobrepõem
    constraint ex_employment_contract_overlap
        exclude using gist (membership_id with =, daterange(valid_from, valid_to, '[]') with &&)
);

create index ix_employment_contract_company on employment_contract (company_id);
-- Achar o contrato em vigor numa data
create index ix_employment_contract_membership_valid on employment_contract (membership_id, valid_from);

alter table employment_contract enable row level security;
alter table employment_contract force row level security;

create policy employment_contract_company_isolation on employment_contract
    using (company_id = nullif(current_setting('app.current_company_id', true), '')::uuid);
