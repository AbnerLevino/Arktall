-- Admissão (ADMISSAO-TECNICO §4 e §6.2; DEC-RH-65…71). A admissão guarda os TERMOS PROPOSTOS; o
-- employment_contract só nasce na conclusão (revisa a RA-06 do v2 — até concluir, a pessoa não está contratada).
create table admission (
    id uuid not null,
    company_id uuid not null references company (id),
    -- vínculo CANDIDATE do admitido; vazio até o aceite do convite
    membership_id uuid,
    invitee_name varchar(150) not null,
    invitee_email varchar(254) not null,
    status varchar(20) not null
        check (status in ('AWAITING_ADMITTEE', 'IN_REVIEW', 'RETURNED', 'WITH_ACCOUNTANT', 'CONCLUDED',
                          'CANCELLED')),
    -- termos propostos
    role varchar(20) not null default 'MEMBER' check (role in ('MEMBER', 'MANAGER', 'HR', 'ADMIN')),
    employment_type varchar(20) not null
        check (employment_type in ('CLT', 'CLT_TRIAL', 'CLT_FIXED_TERM', 'APPRENTICE', 'INTERN', 'TEMPORARY',
                                   'CONTRACTOR')),
    -- catálogo de funções (DEC-RH-58) ainda não existe: sem FK; a v1 usa job_title
    job_function_id uuid,
    job_title varchar(150),
    department_id uuid,
    manager_membership_id uuid,
    start_date date not null,
    end_date date,
    salary_amount numeric(12, 2) check (salary_amount is null or salary_amount >= 0),
    weekly_hours numeric(4, 1) check (weekly_hours is null or weekly_hours > 0),
    contract_value numeric(12, 2) check (contract_value is null or contract_value >= 0),
    first_day_notes varchar(1000),
    created_by_membership_id uuid not null,
    created_at timestamptz not null,
    submitted_at timestamptz,
    exported_at timestamptz,
    concluded_at timestamptz,
    concluded_by_membership_id uuid,
    contract_id uuid,
    cancelled_at timestamptz,
    cancelled_by_membership_id uuid,
    cancel_reason varchar(500),
    updated_at timestamptz not null,
    version bigint not null default 0,
    primary key (id),
    unique (id, company_id),
    foreign key (membership_id, company_id) references membership (id, company_id),
    foreign key (department_id, company_id) references department (id, company_id),
    foreign key (manager_membership_id, company_id) references membership (id, company_id),
    foreign key (created_by_membership_id, company_id) references membership (id, company_id),
    foreign key (concluded_by_membership_id, company_id) references membership (id, company_id),
    foreign key (cancelled_by_membership_id, company_id) references membership (id, company_id),
    foreign key (contract_id, company_id) references employment_contract (id, company_id),
    -- mesmas regras do contrato para os termos propostos (DEC-RH-66)
    check (employment_type <> 'CONTRACTOR' or salary_amount is null),
    check (employment_type = 'CONTRACTOR' or contract_value is null),
    check (employment_type in ('CLT', 'CONTRACTOR') or end_date is not null),
    check (end_date is null or end_date >= start_date),
    -- estados terminais com seus dados
    check ((status = 'CONCLUDED') = (concluded_at is not null and contract_id is not null
                                     and concluded_by_membership_id is not null)),
    check ((status = 'CANCELLED') = (cancelled_at is not null and cancel_reason is not null)),
    check (status = 'AWAITING_ADMITTEE' or status = 'CANCELLED' or membership_id is not null)
);

-- uma admissão em andamento por vínculo e por (empresa, e-mail)
create unique index ux_admission_open_membership on admission (membership_id)
    where membership_id is not null and status not in ('CONCLUDED', 'CANCELLED');
create unique index ux_admission_open_email on admission (company_id, lower(invitee_email))
    where status not in ('CONCLUDED', 'CANCELLED');
create index ix_admission_company_status on admission (company_id, status, start_date);

alter table admission enable row level security;
alter table admission force row level security;
create policy admission_company_isolation on admission
    using (company_id = nullif(current_setting('app.current_company_id', true), '')::uuid);

create table admission_item (
    id uuid not null,
    company_id uuid not null references company (id),
    admission_id uuid not null,
    requirement_id uuid not null references admission_requirement (id),
    requirement_version integer not null,
    -- cópia do "obrigatório" do catálogo no momento da criação: mudar o catálogo não muda admissões em andamento
    required boolean not null,
    status varchar(20) not null
        check (status in ('PENDING', 'SUBMITTED', 'APPROVED', 'RETURNED', 'WAIVED')),
    return_comment varchar(1000),
    waive_reason varchar(1000),
    submitted_at timestamptz,
    reviewed_by_membership_id uuid,
    reviewed_at timestamptz,
    -- aceite eletrônico simples (DEC-RH-69 item 7)
    acknowledged_at timestamptz,
    acknowledged_ip varchar(45),
    acknowledged_user_agent varchar(300),
    acknowledged_document_id uuid,
    updated_at timestamptz not null,
    primary key (id),
    unique (id, company_id),
    unique (admission_id, requirement_id),
    foreign key (admission_id, company_id) references admission (id, company_id),
    foreign key (reviewed_by_membership_id, company_id) references membership (id, company_id),
    foreign key (acknowledged_document_id, company_id) references document (id, company_id),
    check (status <> 'RETURNED' or return_comment is not null),
    check (status <> 'WAIVED' or waive_reason is not null)
);

create index ix_admission_item_admission on admission_item (admission_id);

alter table admission_item enable row level security;
alter table admission_item force row level security;
create policy admission_item_company_isolation on admission_item
    using (company_id = nullif(current_setting('app.current_company_id', true), '')::uuid);
