-- Catálogo de exigências da admissão: a regra como dado (ADMISSAO-TECNICO §6.2, DEC-RH-69 item 4). Cada linha é um
-- item do checklist, numa seção, de um tipo (formulário, arquivo, aceite, documento gerado). A ligação por tipo de
-- contrato diz quais itens cada contrato pede — nenhuma seção escrita à mão por tipo no código.
-- company_id vazio = padrão da plataforma (o modelo já aceita itens da empresa; na v1 não há endpoint para criá-los).
create table admission_requirement (
    id uuid not null,
    company_id uuid references company (id),
    code varchar(60) not null,
    section varchar(20) not null
        check (section in ('PERSONAL', 'DOCUMENTS', 'CONTRACT', 'HEALTH', 'BENEFITS', 'DEPENDENTS', 'BANK',
                           'FIRST_DAY')),
    label varchar(150) not null,
    -- O "por que pedimos" (transparência da LGPD), mostrado ao admitido.
    help_text varchar(600) not null,
    kind varchar(30) not null
        check (kind in ('FORM_SECTION', 'FILE', 'ACKNOWLEDGEMENT', 'GENERATED_DOCUMENT')),
    -- FORM_SECTION: qual parte da ficha o item edita.
    form_code varchar(30)
        check (form_code in ('PERSONAL_DATA', 'SENSITIVE_DATA', 'BANK_ACCOUNT', 'DEPENDENTS', 'BENEFITS')),
    document_type_code varchar(40),
    -- GENERATED_DOCUMENT (e aceite de documento gerado): modelo usado na geração.
    template_code varchar(60),
    required boolean not null,
    sort_order integer not null,
    active boolean not null default true,
    version integer not null default 1 check (version > 0),
    created_at timestamptz not null,
    primary key (id),
    check ((kind = 'FORM_SECTION') = (form_code is not null)),
    check (kind not in ('FILE', 'GENERATED_DOCUMENT') or document_type_code is not null),
    check (kind <> 'GENERATED_DOCUMENT' or template_code is not null)
);

create unique index ux_admission_requirement_version
    on admission_requirement (coalesce(company_id, '00000000-0000-0000-0000-000000000000'::uuid), code, version);

create table admission_requirement_contract_type (
    requirement_id uuid not null references admission_requirement (id),
    -- mesma empresa do item (vazio = plataforma), para o RLS valer aqui também
    company_id uuid references company (id),
    employment_type varchar(20) not null
        check (employment_type in ('CLT', 'CLT_TRIAL', 'CLT_FIXED_TERM', 'APPRENTICE', 'INTERN', 'TEMPORARY',
                                   'CONTRACTOR')),
    primary key (requirement_id, employment_type)
);

-- Seed padrão da plataforma (v1). Grupos: EMP = CLT, CLT_TRIAL, CLT_FIXED_TERM, APPRENTICE (empregado de fato);
-- ALL = os 7 tipos. A lista por tipo de contrato é PROPOSTA até a P-6 (ADMISSAO-TECNICO §14).
create temporary table seed_requirement (
    code varchar(60), section varchar(20), label varchar(150), help_text varchar(600), kind varchar(30),
    form_code varchar(30), document_type_code varchar(40), template_code varchar(60), required boolean,
    sort_order integer, types varchar(200)
) on commit drop;

insert into seed_requirement values
    ('PERSONAL_DATA', 'PERSONAL', 'Seus dados',
     'Nome, nascimento, CPF, endereço e contatos. Vão para o contrato, a ficha de registro e o cadastro que o '
     || 'contador envia ao governo. Usamos só para a sua contratação.',
     'FORM_SECTION', 'PERSONAL_DATA', null, null, true, 10,
     'CLT,CLT_TRIAL,CLT_FIXED_TERM,APPRENTICE,INTERN,TEMPORARY,CONTRACTOR'),
    ('ESOCIAL_DIVERSITY', 'PERSONAL', 'Informações para o eSocial',
     'Raça/cor e deficiência são exigidas pelo eSocial. São dados sensíveis pela LGPD: ficam guardados à parte, só o '
     || 'RH vê e todo acesso fica registrado. Você pode responder "prefiro não informar" na raça/cor.',
     'FORM_SECTION', 'SENSITIVE_DATA', null, null, true, 20, 'CLT,CLT_TRIAL,CLT_FIXED_TERM,APPRENTICE,INTERN'),
    ('PRIVACY_NOTICE', 'PERSONAL', 'Aviso de privacidade',
     'Explica quais dados a empresa guarda sobre você, por quanto tempo e por quê. Pedimos a sua ciência.',
     'ACKNOWLEDGEMENT', null, 'PRIVACY_NOTICE', null, true, 30,
     'CLT,CLT_TRIAL,CLT_FIXED_TERM,APPRENTICE,INTERN,TEMPORARY,CONTRACTOR'),
    ('ID_DOCUMENT', 'DOCUMENTS', 'RG ou CNH',
     'Documento com foto para confirmar a sua identidade no contrato. Pode ser foto pela câmera do celular.',
     'FILE', null, 'ID_DOCUMENT', null, true, 10,
     'CLT,CLT_TRIAL,CLT_FIXED_TERM,APPRENTICE,INTERN,TEMPORARY,CONTRACTOR'),
    ('CPF_DOCUMENT', 'DOCUMENTS', 'CPF',
     'Só se o número do CPF não aparecer no RG ou na CNH.',
     'FILE', null, 'CPF_DOCUMENT', null, false, 20,
     'CLT,CLT_TRIAL,CLT_FIXED_TERM,APPRENTICE,INTERN,TEMPORARY,CONTRACTOR'),
    ('PROOF_OF_ADDRESS', 'DOCUMENTS', 'Comprovante de residência',
     'Conta de consumo recente no seu nome ou declaração. O endereço vai para a ficha de registro.',
     'FILE', null, 'PROOF_OF_ADDRESS', null, true, 30,
     'CLT,CLT_TRIAL,CLT_FIXED_TERM,APPRENTICE,INTERN,TEMPORARY,CONTRACTOR'),
    ('CIVIL_CERTIFICATE', 'DOCUMENTS', 'Certidão de nascimento ou casamento',
     'Exigida para o registro do emprego.',
     'FILE', null, 'CIVIL_CERTIFICATE', null, true, 40, 'CLT,CLT_TRIAL,CLT_FIXED_TERM,APPRENTICE'),
    ('ENROLLMENT_PROOF', 'DOCUMENTS', 'Declaração de matrícula',
     'O estágio só existe com matrícula ativa (Lei 11.788/2008).',
     'FILE', null, 'ENROLLMENT_PROOF', null, true, 50, 'INTERN'),
    ('CNPJ_CARD', 'DOCUMENTS', 'Cartão CNPJ',
     'Comprovante da sua empresa, para o contrato de prestação de serviços.',
     'FILE', null, 'CNPJ_CARD', null, true, 60, 'CONTRACTOR'),
    ('EMPLOYMENT_CONTRACT', 'CONTRACT', 'Contrato de trabalho',
     'Gerado pelo RH com os termos combinados. Você lê e aceita aqui no Arktall, depois do exame apto.',
     'GENERATED_DOCUMENT', null, 'EMPLOYMENT_CONTRACT', 'CLT_CONTRACT', true, 10, 'CLT,CLT_TRIAL,CLT_FIXED_TERM'),
    ('APPRENTICE_CONTRACT', 'CONTRACT', 'Contrato de aprendizagem',
     'Gerado pelo RH com os termos combinados (CLT art. 428).',
     'GENERATED_DOCUMENT', null, 'EMPLOYMENT_CONTRACT', 'APPRENTICE_CONTRACT', true, 10, 'APPRENTICE'),
    ('INTERNSHIP_AGREEMENT', 'CONTRACT', 'Termo de compromisso de estágio',
     'Gerado pelo RH; é assinado por você, pela empresa e pela instituição de ensino.',
     'GENERATED_DOCUMENT', null, 'INTERNSHIP_AGREEMENT', 'INTERNSHIP_AGREEMENT', true, 10, 'INTERN'),
    ('SERVICE_AGREEMENT', 'CONTRACT', 'Contrato de prestação de serviços',
     'Gerado pelo RH com o escopo e o valor combinados.',
     'GENERATED_DOCUMENT', null, 'SERVICE_AGREEMENT', 'SERVICE_AGREEMENT', true, 10, 'CONTRACTOR'),
    ('REGISTRATION_SHEET', 'CONTRACT', 'Ficha de registro',
     'Gerada dos seus dados; é o registro do emprego que a lei exige.',
     'GENERATED_DOCUMENT', null, 'REGISTRATION_SHEET', 'REGISTRATION_SHEET', true, 20,
     'CLT,CLT_TRIAL,CLT_FIXED_TERM,APPRENTICE'),
    ('EQUIPMENT_TERM', 'CONTRACT', 'Termo de responsabilidade de equipamento',
     'Se você receber notebook ou outro equipamento, o RH gera o termo e você confirma o recebimento aqui.',
     'ACKNOWLEDGEMENT', null, 'EQUIPMENT_TERM', 'EQUIPMENT_TERM', false, 30,
     'CLT,CLT_TRIAL,CLT_FIXED_TERM,APPRENTICE,INTERN,TEMPORARY,CONTRACTOR'),
    ('ASO', 'HEALTH', 'Exame admissional (ASO)',
     'O atestado de saúde ocupacional é obrigatório antes do início (NR-7). O RH indica a clínica.',
     'FILE', null, 'ASO', null, true, 10, 'CLT,CLT_TRIAL,CLT_FIXED_TERM,APPRENTICE,INTERN'),
     -- INTERN: o exame no estágio é política da empresa (contract_step_rule OPTIONAL, desligado por padrão, V23).
    ('BENEFITS', 'BENEFITS', 'Vale-transporte',
     'Diga se quer receber vale-transporte. Por lei, pode haver desconto de até 6% do salário.',
     'FORM_SECTION', 'BENEFITS', null, null, true, 10, 'CLT,CLT_TRIAL,CLT_FIXED_TERM,APPRENTICE'),
    ('DEPENDENTS', 'DEPENDENTS', 'Dependentes',
     'Para salário-família e imposto de renda. Pedimos o mínimo sobre cada dependente. Se não tiver, é só confirmar.',
     'FORM_SECTION', 'DEPENDENTS', null, null, true, 10, 'CLT,CLT_TRIAL,CLT_FIXED_TERM,APPRENTICE'),
    ('BANK_ACCOUNT', 'BANK', 'Dados bancários',
     'Conta para receber o pagamento. No PJ, a conta da sua empresa.',
     'FORM_SECTION', 'BANK_ACCOUNT', null, null, true, 10,
     'CLT,CLT_TRIAL,CLT_FIXED_TERM,APPRENTICE,INTERN,CONTRACTOR'),
    ('FIRST_DAY', 'FIRST_DAY', 'Orientações do primeiro dia',
     'Onde ir, a que horas e por quem chamar. Confirme quando tiver lido.',
     'ACKNOWLEDGEMENT', null, null, null, false, 10,
     'CLT,CLT_TRIAL,CLT_FIXED_TERM,APPRENTICE,INTERN,TEMPORARY,CONTRACTOR');

insert into admission_requirement (id, company_id, code, section, label, help_text, kind, form_code,
                                   document_type_code, template_code, required, sort_order, created_at)
select gen_random_uuid(), null, code, section, label, help_text, kind, form_code, document_type_code, template_code,
       required, sort_order, now()
from seed_requirement;

insert into admission_requirement_contract_type (requirement_id, company_id, employment_type)
select r.id, null, t.employment_type
from seed_requirement s
join admission_requirement r on r.code = s.code and r.company_id is null
cross join lateral unnest(string_to_array(s.types, ',')) as t(employment_type);

-- RLS só depois do seed: as linhas da plataforma entram aqui, por migration; o app nunca as grava (policies por
-- comando, mesmo cuidado com o FORCE do DEC-RH-54 e do document_template).
alter table admission_requirement enable row level security;
alter table admission_requirement force row level security;
create policy admission_requirement_read on admission_requirement for select
    using (company_id is null
           or company_id = nullif(current_setting('app.current_company_id', true), '')::uuid);
create policy admission_requirement_insert on admission_requirement for insert
    with check (company_id = nullif(current_setting('app.current_company_id', true), '')::uuid);
create policy admission_requirement_update on admission_requirement for update
    using (company_id = nullif(current_setting('app.current_company_id', true), '')::uuid);
create policy admission_requirement_delete on admission_requirement for delete
    using (company_id = nullif(current_setting('app.current_company_id', true), '')::uuid);

alter table admission_requirement_contract_type enable row level security;
alter table admission_requirement_contract_type force row level security;
create policy admission_requirement_contract_type_read on admission_requirement_contract_type for select
    using (company_id is null
           or company_id = nullif(current_setting('app.current_company_id', true), '')::uuid);
create policy admission_requirement_contract_type_insert on admission_requirement_contract_type for insert
    with check (company_id = nullif(current_setting('app.current_company_id', true), '')::uuid);
create policy admission_requirement_contract_type_delete on admission_requirement_contract_type for delete
    using (company_id = nullif(current_setting('app.current_company_id', true), '')::uuid);
