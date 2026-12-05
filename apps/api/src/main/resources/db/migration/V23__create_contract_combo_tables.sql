-- Combos de contrato e cargos (DEC-RH-99, DEC-RH-100).
--
-- contract_step_rule: o que cada tipo de contrato exige, por etapa do caminho da admissão. Da plataforma (a lei é a
-- mesma para todos): sem company_id e sem RLS, só leitura para o app — o mesmo padrão da retention_policy (V15).
-- Versionada por valid_from: se a lei mudar, entra uma linha nova; a antiga continua explicando o passado.
--   mode REQUIRED = sempre faz parte do combo (a lei ou o próprio contrato exigem); a empresa não desliga.
--   mode OPTIONAL = política da empresa; default_on diz como nasce.
-- TODAS as linhas são PROPOSTA até a validação com contador (P-6).
create table contract_step_rule (
    id uuid not null,
    employment_type varchar(20) not null
        check (employment_type in ('CLT', 'CLT_TRIAL', 'CLT_FIXED_TERM', 'APPRENTICE', 'INTERN', 'TEMPORARY',
                                   'CONTRACTOR')),
    step_code varchar(20) not null
        check (step_code in ('PROPOSAL', 'COLLECTION', 'MEDICAL_EXAM', 'SIGNATURES', 'REGISTRATION', 'FIRST_DAY')),
    mode varchar(10) not null check (mode in ('REQUIRED', 'OPTIONAL')),
    default_on boolean not null,
    -- evento do eSocial da etapa de registro (S-2200, S-2300)
    esocial_event varchar(10),
    -- prazo da etapa em dias antes do início (1 = até a véspera); vazio = sem prazo calculado
    due_days_before_start integer check (due_days_before_start is null or due_days_before_start >= 0),
    legal_basis varchar(300),
    valid_from date not null,
    status varchar(20) not null check (status in ('PROPOSTA', 'VALIDADA')),
    primary key (id),
    unique (employment_type, step_code, valid_from),
    check (mode = 'OPTIONAL' or default_on),
    check ((step_code = 'REGISTRATION') = (esocial_event is not null))
);

create temporary table seed_step (
    types varchar(200), step_code varchar(20), mode varchar(10), default_on boolean, esocial_event varchar(10),
    due_days integer, legal_basis varchar(300)
) on commit drop;

insert into seed_step values
    ('CLT,CLT_TRIAL,CLT_FIXED_TERM,APPRENTICE,INTERN,CONTRACTOR', 'PROPOSAL', 'REQUIRED', true, null, null,
     'Termos combinados antes da coleta'),
    ('CLT,CLT_TRIAL,CLT_FIXED_TERM,APPRENTICE,INTERN,TEMPORARY,CONTRACTOR', 'COLLECTION', 'REQUIRED', true, null,
     null, 'Ficha e documentos da pessoa'),
    ('CLT,CLT_TRIAL,CLT_FIXED_TERM,APPRENTICE', 'MEDICAL_EXAM', 'REQUIRED', true, null, null,
     'NR-7, item 7.4.3.1: exame admissional antes de assumir as atividades'),
    ('INTERN', 'MEDICAL_EXAM', 'OPTIONAL', false, null, null,
     'Estágio: exame é política da empresa (Lei 11.788/2008, art. 14)'),
    ('CLT,CLT_TRIAL,CLT_FIXED_TERM', 'SIGNATURES', 'REQUIRED', true, null, null, 'Contrato de trabalho (CLT art. 443)'),
    ('APPRENTICE', 'SIGNATURES', 'REQUIRED', true, null, null, 'Contrato de aprendizagem (CLT art. 428)'),
    ('INTERN', 'SIGNATURES', 'REQUIRED', true, null, null,
     'Termo de compromisso: estudante, empresa e escola (Lei 11.788/2008, art. 3º)'),
    ('CONTRACTOR', 'SIGNATURES', 'REQUIRED', true, null, null, 'Contrato de prestação de serviços (CC art. 593)'),
    ('TEMPORARY', 'SIGNATURES', 'OPTIONAL', true, null, null,
     'Temporário: contrato é da agência; aqui só os termos da empresa (Lei 6.019/1974)'),
    ('CLT,CLT_TRIAL,CLT_FIXED_TERM,APPRENTICE', 'REGISTRATION', 'REQUIRED', true, 'S-2200', 1,
     'eSocial S-2200: até o dia anterior ao início'),
    ('INTERN', 'REGISTRATION', 'REQUIRED', true, 'S-2300', null,
     'eSocial S-2300 (trabalhador sem vínculo): prazo a validar com contador'),
    ('CLT,CLT_TRIAL,CLT_FIXED_TERM,APPRENTICE,INTERN,TEMPORARY,CONTRACTOR', 'FIRST_DAY', 'REQUIRED', true, null,
     null, 'Preparação do primeiro dia');

insert into contract_step_rule (id, employment_type, step_code, mode, default_on, esocial_event,
                                due_days_before_start, legal_basis, valid_from, status)
select gen_random_uuid(), t.employment_type, s.step_code, s.mode, s.default_on, s.esocial_event, s.due_days,
       s.legal_basis, date '2000-01-01', 'PROPOSTA'
from seed_step s
cross join lateral unnest(string_to_array(s.types, ',')) as t(employment_type);

-- Política da empresa por tipo de contrato (o "liga e ajusta" do combo). Sem linha = padrão do combo: tipo ligado,
-- etapas opcionais conforme default_on, experiência 45 + 45.
create table company_contract_setting (
    company_id uuid not null references company (id),
    employment_type varchar(20) not null
        check (employment_type in ('CLT', 'CLT_TRIAL', 'CLT_FIXED_TERM', 'APPRENTICE', 'INTERN', 'TEMPORARY',
                                   'CONTRACTOR')),
    enabled boolean not null,
    -- etapas OPTIONAL ligadas pela empresa (vazio = default_on da regra); só valem para etapas OPTIONAL
    medical_exam boolean,
    signatures boolean,
    -- experiência: primeiro período e prorrogação, em dias (CLT arts. 445 e 451: até 90 no total, uma prorrogação)
    trial_first_days integer check (trial_first_days is null or trial_first_days between 1 and 90),
    trial_second_days integer check (trial_second_days is null or trial_second_days between 0 and 89),
    updated_by_membership_id uuid not null,
    updated_at timestamptz not null,
    primary key (company_id, employment_type),
    foreign key (updated_by_membership_id, company_id) references membership (id, company_id),
    check (trial_first_days is null or trial_first_days + coalesce(trial_second_days, 0) <= 90),
    check (employment_type = 'CLT_TRIAL' or (trial_first_days is null and trial_second_days is null))
);

alter table company_contract_setting enable row level security;
alter table company_contract_setting force row level security;
create policy company_contract_setting_company_isolation on company_contract_setting
    using (company_id = nullif(current_setting('app.current_company_id', true), '')::uuid);

-- Cargos da empresa (DEC-RH-100): lista simples para o dropdown da admissão; a família só agrupa. O desenho completo
-- (família → cargo → nível, CBO) fica para uma rodada própria.
create table job_position (
    id uuid not null,
    company_id uuid not null references company (id),
    name varchar(120) not null check (length(trim(name)) > 0),
    family varchar(80),
    active boolean not null default true,
    created_by_membership_id uuid not null,
    created_at timestamptz not null,
    primary key (id),
    unique (id, company_id),
    foreign key (created_by_membership_id, company_id) references membership (id, company_id)
);

create unique index ux_job_position_name on job_position (company_id, lower(name)) where active;

alter table job_position enable row level security;
alter table job_position force row level security;
create policy job_position_company_isolation on job_position
    using (company_id = nullif(current_setting('app.current_company_id', true), '')::uuid);

-- A admissão aponta para o cargo (o job_title continua guardando o nome, para os documentos) e guarda o nível.
alter table admission rename column job_function_id to job_position_id;
alter table admission add constraint fk_admission_job_position
    foreign key (job_position_id, company_id) references job_position (id, company_id);
alter table admission add column job_level varchar(20)
    check (job_level in ('JUNIOR', 'MID', 'SENIOR', 'SPECIALIST'));
