-- Retenção de documentos como dado (DA-07, DEC-RH-69 item 6; ADMISSAO-TECNICO §8). Da plataforma (a lei é a mesma
-- para todos): sem company_id e sem RLS — é tabela de referência, só leitura para o app (nenhum endpoint escreve).
-- Versionada por valid_from: se a lei mudar, documentos novos usam a nova linha; os antigos mantêm a sua.
-- TODOS os prazos abaixo são PROPOSTA (trazidos pelo fundador em 2026-11-30) até validação com contador/jurídico (P-6).
create table retention_policy (
    id uuid not null,
    code varchar(40) not null,
    -- Tipo de documento a que se aplica; '*' = qualquer documento (usado no fim da finalidade do candidato).
    document_type_code varchar(40) not null,
    trigger varchar(30) not null
        check (trigger in ('PERMANENT', 'AFTER_TERMINATION', 'AFTER_DOCUMENT_DATE', 'AFTER_BENEFIT_END',
                           'END_OF_PURPOSE', 'CONSENT')),
    duration_years integer check (duration_years is null or duration_years >= 0),
    min_years_after_termination integer check (min_years_after_termination is null
                                               or min_years_after_termination >= 0),
    legal_basis varchar(300) not null,
    valid_from date not null,
    status varchar(20) not null check (status in ('PROPOSTA', 'VALIDADA')),
    primary key (id),
    unique (document_type_code, valid_from),
    check (trigger in ('PERMANENT', 'END_OF_PURPOSE', 'CONSENT') or duration_years is not null)
);

insert into retention_policy (id, code, document_type_code, trigger, duration_years, min_years_after_termination,
                              legal_basis, valid_from, status)
values
    -- Contrato e ficha/livro de registro: permanente (fins previdenciários e comprovação de vínculo).
    (gen_random_uuid(), 'CONTRACT_PERMANENT', 'EMPLOYMENT_CONTRACT', 'PERMANENT', null, null,
     'Fins previdenciários e comprovação de vínculo', date '2000-01-01', 'PROPOSTA'),
    (gen_random_uuid(), 'CONTRACT_PERMANENT', 'REGISTRATION_SHEET', 'PERMANENT', null, null,
     'Ficha/livro de registro: fins previdenciários e comprovação de vínculo', date '2000-01-01', 'PROPOSTA'),
    -- Estágio e PJ não são contrato de trabalho; guardados como permanentes por conservadorismo até a P-6.
    (gen_random_uuid(), 'CONTRACT_PERMANENT', 'INTERNSHIP_AGREEMENT', 'PERMANENT', null, null,
     'Termo de compromisso de estágio (Lei 11.788/2008): conservador até validação', date '2000-01-01', 'PROPOSTA'),
    (gen_random_uuid(), 'CONTRACT_PERMANENT', 'SERVICE_AGREEMENT', 'PERMANENT', null, null,
     'Contrato de prestação de serviços (PJ): conservador até validação', date '2000-01-01', 'PROPOSTA'),
    -- ASO e prontuário clínico: 20 anos após o desligamento.
    (gen_random_uuid(), 'ASO_20Y', 'ASO', 'AFTER_TERMINATION', 20, null,
     'NR-7 / Portaria MTb 3.214/1978', date '2000-01-01', 'PROPOSTA'),
    -- Documentos pessoais e gerais: 5 anos do documento, mínimo de 2 após a rescisão.
    (gen_random_uuid(), 'GENERAL_5Y_MIN2', 'ID_DOCUMENT', 'AFTER_DOCUMENT_DATE', 5, 2,
     'Prescrição trabalhista (CF art. 7º, XXIX; CLT art. 11)', date '2000-01-01', 'PROPOSTA'),
    (gen_random_uuid(), 'GENERAL_5Y_MIN2', 'CPF_DOCUMENT', 'AFTER_DOCUMENT_DATE', 5, 2,
     'Prescrição trabalhista (CF art. 7º, XXIX; CLT art. 11)', date '2000-01-01', 'PROPOSTA'),
    (gen_random_uuid(), 'GENERAL_5Y_MIN2', 'PROOF_OF_ADDRESS', 'AFTER_DOCUMENT_DATE', 5, 2,
     'Prescrição trabalhista (CF art. 7º, XXIX; CLT art. 11)', date '2000-01-01', 'PROPOSTA'),
    (gen_random_uuid(), 'GENERAL_5Y_MIN2', 'CIVIL_CERTIFICATE', 'AFTER_DOCUMENT_DATE', 5, 2,
     'Prescrição trabalhista (CF art. 7º, XXIX; CLT art. 11)', date '2000-01-01', 'PROPOSTA'),
    (gen_random_uuid(), 'GENERAL_5Y_MIN2', 'TRANSPORT_VOUCHER_TERM', 'AFTER_DOCUMENT_DATE', 5, 2,
     'Prescrição trabalhista (CF art. 7º, XXIX; CLT art. 11)', date '2000-01-01', 'PROPOSTA'),
    (gen_random_uuid(), 'GENERAL_5Y_MIN2', 'HOURS_AGREEMENT', 'AFTER_DOCUMENT_DATE', 5, 2,
     'Prescrição trabalhista (CF art. 7º, XXIX; CLT art. 11)', date '2000-01-01', 'PROPOSTA'),
    (gen_random_uuid(), 'GENERAL_5Y_MIN2', 'EQUIPMENT_TERM', 'AFTER_DOCUMENT_DATE', 5, 2,
     'Prescrição trabalhista (CF art. 7º, XXIX; CLT art. 11)', date '2000-01-01', 'PROPOSTA'),
    (gen_random_uuid(), 'GENERAL_5Y_MIN2', 'ENROLLMENT_PROOF', 'AFTER_DOCUMENT_DATE', 5, 2,
     'Prescrição trabalhista (CF art. 7º, XXIX; CLT art. 11)', date '2000-01-01', 'PROPOSTA'),
    (gen_random_uuid(), 'GENERAL_5Y_MIN2', 'CNPJ_CARD', 'AFTER_DOCUMENT_DATE', 5, 2,
     'Prescrição (CF art. 7º, XXIX; CLT art. 11), aplicada ao PJ por conservadorismo', date '2000-01-01',
     'PROPOSTA'),
    (gen_random_uuid(), 'GENERAL_5Y_MIN2', 'PRIVACY_NOTICE', 'AFTER_DOCUMENT_DATE', 5, 2,
     'Comprovação da ciência do aviso de privacidade (LGPD art. 9º)', date '2000-01-01', 'PROPOSTA'),
    -- Declaração de dependentes (salário-família / IRRF): 5 anos após o fim do benefício.
    (gen_random_uuid(), 'DEPENDENTS_5Y', 'DEPENDENTS_DECLARATION', 'AFTER_BENEFIT_END', 5, null,
     'Legislação previdenciária e tributária', date '2000-01-01', 'PROPOSTA'),
    -- Candidato não contratado (admissão cancelada): até o fim da finalidade (LGPD arts. 15 e 16).
    (gen_random_uuid(), 'CANDIDATE_END_OF_PURPOSE', '*', 'END_OF_PURPOSE', 0, null,
     'LGPD arts. 15 e 16 (término do tratamento)', date '2000-01-01', 'PROPOSTA');
