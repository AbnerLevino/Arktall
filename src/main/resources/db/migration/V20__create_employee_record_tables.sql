-- Ficha do colaborador em tabelas separadas (ADMISSAO-TECNICO §6.3; DEC-RH-69 itens 3 e 8). Uma ficha por vínculo
-- (nasce na admissão, segue depois da contratação). JSONB só para campos personalizados da empresa. Histórico de
-- mudanças pela audit_log (nomes dos campos alterados, nunca os valores). CPF e dados bancários ficam identificados
-- aqui para a criptografia entrar depois sem reestruturar (§7.4) — portão: nenhum dado real antes dela.
create table employee_record (
    id uuid not null,
    company_id uuid not null references company (id),
    membership_id uuid not null,
    full_name varchar(150),
    social_name varchar(150),
    birth_date date,
    cpf varchar(11) check (cpf ~ '^[0-9]{11}$'),
    nationality varchar(60),
    birthplace varchar(100),
    marital_status varchar(20)
        check (marital_status in ('SINGLE', 'MARRIED', 'STABLE_UNION', 'DIVORCED', 'SEPARATED', 'WIDOWED')),
    education_level varchar(30)
        check (education_level in ('ELEMENTARY_INCOMPLETE', 'ELEMENTARY', 'HIGH_SCHOOL_INCOMPLETE', 'HIGH_SCHOOL',
                                   'HIGHER_INCOMPLETE', 'HIGHER', 'POSTGRADUATE', 'MASTER', 'DOCTORATE')),
    mother_name varchar(150),
    pis_nis varchar(11) check (pis_nis ~ '^[0-9]{11}$'),
    postal_code varchar(8) check (postal_code ~ '^[0-9]{8}$'),
    street varchar(150),
    number varchar(20),
    complement varchar(100),
    district varchar(100),
    city varchar(100),
    state varchar(2) check (state ~ '^[A-Z]{2}$'),
    phone varchar(20),
    personal_email varchar(254),
    emergency_contact_name varchar(150),
    emergency_contact_phone varchar(20),
    -- Benefícios (seção BENEFITS): opção pelo vale-transporte
    transport_voucher_opt_in boolean,
    -- Dependentes (seção DEPENDENTS): confirmação explícita de "não tenho dependentes"
    no_dependents boolean,
    custom_fields jsonb not null default '{}'::jsonb,
    updated_at timestamptz not null,
    primary key (id),
    unique (id, company_id),
    unique (membership_id),
    foreign key (membership_id, company_id) references membership (id, company_id)
);

-- Dados sensíveis isolados (LGPD art. 5º, II): acesso só ADMIN/HR, toda leitura auditada.
create table employee_sensitive_data (
    id uuid not null,
    company_id uuid not null references company (id),
    membership_id uuid not null,
    race_color varchar(20)
        check (race_color in ('WHITE', 'BLACK', 'BROWN', 'YELLOW', 'INDIGENOUS', 'NOT_INFORMED')),
    has_disability boolean,
    disability_type varchar(30)
        check (disability_type in ('PHYSICAL', 'HEARING', 'VISUAL', 'INTELLECTUAL', 'MENTAL', 'REHABILITATED')),
    updated_at timestamptz not null,
    primary key (id),
    unique (membership_id),
    foreign key (membership_id, company_id) references membership (id, company_id),
    check (has_disability is distinct from false or disability_type is null)
);

create table employee_bank_account (
    id uuid not null,
    company_id uuid not null references company (id),
    membership_id uuid not null,
    bank_code varchar(3) not null check (bank_code ~ '^[0-9]{3}$'),
    branch varchar(10) not null,
    account_number varchar(20) not null,
    account_type varchar(20) not null check (account_type in ('CHECKING', 'SAVINGS', 'SALARY', 'PAYMENT')),
    pix_key varchar(100),
    valid_from date not null,
    valid_to date,
    primary key (id),
    foreign key (membership_id, company_id) references membership (id, company_id),
    check (valid_to is null or valid_to >= valid_from)
);

create unique index ux_employee_bank_account_open on employee_bank_account (membership_id) where valid_to is null;

-- Dados de crianças: o mínimo necessário (nome, nascimento, parentesco; CPF só quando o IR exige).
create table employee_dependent (
    id uuid not null,
    company_id uuid not null references company (id),
    membership_id uuid not null,
    full_name varchar(150) not null,
    birth_date date not null,
    cpf varchar(11) check (cpf ~ '^[0-9]{11}$'),
    relationship varchar(20) not null
        check (relationship in ('CHILD', 'STEPCHILD', 'SPOUSE', 'PARTNER', 'PARENT', 'OTHER')),
    for_income_tax boolean not null,
    for_family_allowance boolean not null,
    valid_from date not null,
    valid_to date,
    primary key (id),
    foreign key (membership_id, company_id) references membership (id, company_id),
    check (not for_income_tax or cpf is not null)
);

create index ix_employee_dependent_membership on employee_dependent (membership_id);

alter table employee_record enable row level security;
alter table employee_record force row level security;
create policy employee_record_company_isolation on employee_record
    using (company_id = nullif(current_setting('app.current_company_id', true), '')::uuid);

alter table employee_sensitive_data enable row level security;
alter table employee_sensitive_data force row level security;
create policy employee_sensitive_data_company_isolation on employee_sensitive_data
    using (company_id = nullif(current_setting('app.current_company_id', true), '')::uuid);

alter table employee_bank_account enable row level security;
alter table employee_bank_account force row level security;
create policy employee_bank_account_company_isolation on employee_bank_account
    using (company_id = nullif(current_setting('app.current_company_id', true), '')::uuid);

alter table employee_dependent enable row level security;
alter table employee_dependent force row level security;
create policy employee_dependent_company_isolation on employee_dependent
    using (company_id = nullif(current_setting('app.current_company_id', true), '')::uuid);
