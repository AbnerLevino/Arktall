# Admissão — especificação técnica (2026-11-30)

> **Status (2026-11-30): adotado.** Rodada feita: decisões `DEC-RH-65` a `DEC-RH-71` em `docs/DECISOES-TECNICAS.md`
> (os números `DEC-RH-59+` citados abaixo já estavam em uso). Onde este texto e as decisões divergem, valem as decisões.
>
> **Status original: especificação para a rodada de decisão da fase de Admissão.** Escrita a partir da conversa de planejamento
> do fundador em 2026-11-30. Itens **[F]** foram decididos pelo fundador; itens **[R]** são recomendação e precisam de
> confirmação registrada em `docs/DECISOES-TECNICAS.md` antes de virar código (protocolo do `CLAUDE.md`).
> Baseia-se no que já existe: `docs/modelo-de-dados-v2.md` §8 (proposta da primeira entrega), `DEC-RH-47` (admissão é o
> que vende agora), `DEC-RH-53` e `docs/CONTRATOS-E-PROCESSOS-DP.md` (tipos de contrato), `DEC-RH-56`/`57` (outbox e API
> externa fora da transação). Onde este documento revisa o v2, diz explicitamente.
>
> **Ao adotar este documento:** incluí-lo no "Mapa dos documentos" do `CLAUDE.md` (categoria "Ativos") e registrar as
> decisões da seção 12 como `DEC-RH-59` em diante.

---

## 1. Objetivo

A admissão transforma **a pessoa escolhida** em **colaborador ativo e regularizado**: coleta os dados e documentos certos
para o tipo de contrato, revisa item a item, gera os documentos da empresa a partir dos dados, entrega um pacote limpo ao
contador e prepara o primeiro dia (acessos, equipamento, comunicação) por eventos.

**Não faz:** cálculo de folha, envio ao eSocial, registro oficial perante o governo — isso é do contador (`DEC-RH-42`).

**Entradas:** admissão direta pelo RH (agora); candidatura aprovada no recrutamento (futuro, sem redigitar dados).
**Saída:** vínculo `EMPLOYEE` com `employment_contract` vigente, documentos guardados com retenção calculada, eventos
publicados.

## 2. Pré-requisitos (não começar antes)

| Pré-requisito | Onde | Por quê |
|---|---|---|
| `employment_contract` com vigência e `employment_type` | Fase 0, passo 0.8 (`DEC-RH-53`) | A admissão termina criando o contrato |
| P-1 + `GET /api/me` | Fase 0, passo 0.5; Fase 1, passo 1b | O admitido precisa saber em que empresa está |
| Convite de equipe (`company_invite`) | Fase 1, passo 3 | O admitido entra pelo convite com a conta global |
| Outbox de eventos | Fase 2, passo 2.1 (`DEC-RH-56`) | A conclusão publica eventos para Acessos e mural |
| Catálogo de funções (opcional) | Fase 2, passo 2.3 (`DEC-RH-58`) | Se existir, a admissão usa `job_function_id`; senão, `job_title` |

**Posição no plano [R]:** fase própria de **Admissão**, separada do recrutamento, logo depois do Acessos v1 (proposta de
reorganização das fases de 2026-11-30; confirmar na rodada e atualizar o "Plano de Execução em Fases" do `CLAUDE.md`).

**Regra que continua valendo [E]:** nenhum **dado real** de pessoa entra no sistema antes de: criptografia dos dados
sensíveis ligada (seção 7.4), retenção validada com contador/jurídico (seção 8) e orientação jurídica sobre os modelos de
documento. Até lá: dados de demonstração.

## 3. Atores e permissões

| Ator | Como entra | O que pode |
|---|---|---|
| `ADMIN` / `HR` | Vínculo da empresa | Iniciar, acompanhar, revisar itens, devolver, dispensar item, gerar documentos, exportar ao contador, concluir, cancelar |
| `MANAGER` | Vínculo da empresa | Ver admissões do próprio departamento (sem dados sensíveis, sem salário — RN-07) e receber aviso |
| Admitido | Convite → conta global → vínculo `CANDIDATE` na empresa | Ver e preencher **só a própria** admissão; enviar arquivos; dar aceites |
| Contador | v1: recebe o pacote exportado. Futuro: vínculo `EXTERNAL`/`ACCOUNTANT` (v2 §8.1) | v1: nada dentro do sistema. Futuro: validar ou devolver o pacote |
| Responsáveis de Acessos/TI | Via eventos | Recebem tarefas; não veem a tela de admissão |

**Regra [R]:** o admitido é autorizado por **posse da admissão** (`admission.membership_id` = vínculo dele), não por
papel — `CANDIDATE` não tem papel (RI-01). Criar uma checagem própria (ex.: `AdmissionAccess`) em vez de abrir exceção em
`@RequireRole`.

## 4. Fluxo e máquina de estados

### 4.1 Fluxo

1. **RH inicia** (assistente em 4 passos): Pessoa (nome, e-mail) → Contrato (tipo, função/cargo, salário e jornada ou
   valor e prazo, início, fim quando a lei exige) → Lotação (departamento, gestor) → Revisão.
2. O sistema cria a `admission` com os **termos propostos**, gera os `admission_item` a partir do catálogo de exigências
   do tipo de contrato (seção 6.3) e cria o convite para o e-mail informado.
3. **Admitido aceita o convite** (conta global nova ou existente) → o sistema cria o vínculo `CANDIDATE` e liga à admissão.
4. **Admitido preenche** por seções: ficha, arquivos, aceites. Salvamento automático por seção.
5. **RH revisa item a item:** aprova, devolve com comentário ou dispensa (com motivo). Admitido corrige só o devolvido.
6. **Documentos da empresa são gerados** dos modelos (contrato, termo de estágio, termo de equipamento etc.).
7. **Pacote ao contador:** v1 = exportação em ZIP (seção 9). Futuro = validação dentro do sistema.
8. **RH conclui:** na mesma transação, `MembershipService.hireCandidate` converte o vínculo em `EMPLOYEE`, cria o
   `employment_contract` com os termos da admissão, grava os eventos na outbox e calcula a retenção dos documentos que
   dependem da admissão.
9. **Primeiro dia:** as tarefas de acesso nascem com prazo = **um dia antes** da data de início.

### 4.2 Estados da admissão (`admission.status`)

| Estado | Significado | Sai para |
|---|---|---|
| `AWAITING_ADMITTEE` | Convite enviado ou admitido preenchendo | `IN_REVIEW` (admitido envia), `CANCELLED` |
| `IN_REVIEW` | RH revisando | `RETURNED`, `WITH_ACCOUNTANT`, `CONCLUDED`, `CANCELLED` |
| `RETURNED` | Algum item devolvido | `IN_REVIEW` (admitido reenvia), `CANCELLED` |
| `WITH_ACCOUNTANT` | Pacote exportado/enviado ao contador | `IN_REVIEW` (contador apontou problema), `CONCLUDED`, `CANCELLED` |
| `CONCLUDED` | Colaborador ativo | — (terminal) |
| `CANCELLED` | Desistência ou erro, com motivo | — (terminal) |

Regras (aplicação, RA-11 revisada):
- Só vai a `CONCLUDED` com **todos os itens obrigatórios** em `APPROVED` ou `WAIVED`.
- `WAIVED` exige motivo e fica na auditoria.
- `CANCELLED` em admissão com vínculo `CANDIDATE` encerra o vínculo (`end_date`, motivo) — não apaga.
- Transições inválidas lançam exceção de domínio (padrão do projeto: exceção específica + `ApiExceptionHandler`).
- A máquina de estados fica numa classe pura, sem acesso a banco, com testes unitários de todas as transições.

### 4.3 Estados do item (`admission_item.status`)

`PENDING` → `SUBMITTED` → `APPROVED` | `RETURNED` (→ `SUBMITTED`) | `WAIVED`. Um item `APPROVED` volta a `RETURNED` só por
ação explícita do RH (com comentário).

## 5. Telas

> **[F]** Telas bem pensadas, sem cara de "feito por IA": espaçamento, hierarquia, cor e lugar certos. **[F]** O
> checklist é **por seções**, criativo e versátil, nunca uma lista chata. **[F]** Primeira experiência do admitido
> pensada para **celular e computador**. **[F]** Nesta fase o frontend é **simples**, para ser refinado depois — mas já
> com a estrutura e as ideias abaixo, sem fechar caminhos.

### 5.1 RH — app RH › Admissões
- **Lista:** cada admissão com nome, função, tipo de contrato, data de início, estado e progresso ("4 de 7"). Filtros por
  estado. Destaque para "começa em menos de 7 dias com pendências".
- **Nova admissão:** assistente em 4 passos (seção 4.1).
- **Detalhe:** cabeçalho (pessoa, função, início, estado, ações); **seções** com seus itens e o estado de cada um; ficha
  (somente leitura para o RH, com os sensíveis ocultos por padrão); documentos; **linha do tempo** vinda da auditoria.
- Ações por item: aprovar, devolver (comentário obrigatório), dispensar (motivo obrigatório), ver arquivo.

### 5.2 Admitido — "Bem-vinda à Arktall"
- Mobile first; funciona igual no computador.
- Seções (ordem sugerida): **Sobre você**, **Documentos**, **Contrato**, **Saúde** (exame admissional), **Benefícios**
  (ex.: vale-transporte), **Dependentes**, **Dados bancários**, **Primeiro dia**. Só aparecem as seções que o tipo de
  contrato exige.
- Cada seção mostra **por que** aqueles dados são pedidos (transparência da LGPD) e o progresso.
- Envio de arquivo pela câmera do celular; prévia antes de enviar; salvamento automático.
- Item devolvido aparece em destaque com o comentário do RH.
- Estado geral sempre visível ("O RH está revisando seus documentos").

### 5.3 Início
- RH: "N admissões aguardando sua revisão"; "Beatriz começa segunda — 2 pendências".
- Gestor: "Beatriz começa no seu time segunda-feira".
- Mural (futuro, só se o admin permitir e só depois de concluída): boas-vindas.

### 5.4 Regras de implementação do frontend
- Mesma stack do `MVP-1-DESENHO-TECNICO.md`. Pacote `apps/ui/src/features/admission`.
- Dados de demonstração via **MSW** no mesmo formato da API (os componentes chamam a API "de verdade").
- Componentes de seção e item genéricos, dirigidos pelos dados do catálogo — **nenhuma seção escrita à mão por tipo de
  contrato**.

## 6. Modelo de dados

Convenções do projeto valem para todas as tabelas: UUID, `TIMESTAMPTZ`/`DATE`, enum como `VARCHAR` + `CHECK`, FKs
compostas `(id, company_id)`, **RLS com `FORCE`**, histórico só de acréscimo. Nomes em inglês. Tudo abaixo é proposta
[R] para a rodada; colunas exatas podem mudar.

### 6.1 Núcleo (usado também por Acessos e TI)

**`stored_file`** — metadados de arquivo enviado (o conteúdo fica no armazenamento, seção 7.2).
`id`, `company_id`, `storage_key`, `original_name`, `content_type`, `size_bytes`, `sha256`, `uploaded_by_person_id`,
`created_at`.

**`document`** — revisa o v2 §8.2: documento gerado ou enviado, **imutável**.
`id`, `company_id`, `membership_id`, `document_type_code`, `origin` (`GENERATED`, `UPLOADED`), `file_id` (FK
`stored_file`), `template_id`, `template_version`, `data_snapshot` (`JSONB`, só para gerados), `supersedes_document_id`,
`admission_item_id` (opcional), `document_date`, **`retention_policy_code`**, **`retention_basis_date`** (o marco),
**`retain_until`** (vazio = ainda não calculável ou permanente), **`legal_hold`** (bool), `disposal_eligible_at`,
`disposed_at`, `disposed_by`, `created_by`, `created_at`.

**`document_template`** — modelo versionado (v2 §8.2), agora em **HTML com variáveis**.
`id`, `company_id` (vazio = modelo da plataforma), `code`, `version`, `name`, `body`, `variables_schema` (`JSONB`),
`active`, `created_at`. `UNIQUE (company_id, code, version)`.

**`retention_policy`** — **novo**: a retenção como dado, versionada (seção 8).
`id`, `code`, `document_type_code`, `trigger` (`PERMANENT`, `AFTER_TERMINATION`, `AFTER_DOCUMENT_DATE`,
`AFTER_BENEFIT_END`, `END_OF_PURPOSE`, `CONSENT`), `duration_years`, `min_years_after_termination`, `legal_basis`,
`valid_from`, `status` (`PROPOSTA`, `VALIDADA`). Sem `company_id`: é da plataforma (a lei é a mesma para todos).

**`audit_log`** — v2 §8.2, mantida, com uma mudança de mecanismo (seção 7.3).

### 6.2 Admissão

**`admission`**
`id`, `company_id`, `membership_id` (vazio até o aceite do convite), `invite_id`, `invitee_name`, `invitee_email`,
`status`, **termos propostos:** `employment_type`, `job_function_id` (opcional) ou `job_title`, `department_id`,
`manager_membership_id`, `start_date`, `end_date`, `salary_amount`, `weekly_hours`, `contract_value` (PJ);
`created_by_membership_id`, `created_at`, `submitted_at`, `concluded_at`, `concluded_by_membership_id`, `contract_id`
(preenchido na conclusão), `cancelled_at`, `cancel_reason`.
**Revisa o v2:** o contrato **não** é criado ao iniciar (RA-06 do v2); os termos ficam propostos na admissão e o
`employment_contract` nasce na conclusão. Motivo: até concluir, a pessoa ainda não está contratada.

**`admission_requirement`** — catálogo de exigências, **regra como dado**.
`id`, `company_id` (vazio = padrão da plataforma), `code`, `section` (`PERSONAL`, `DOCUMENTS`, `CONTRACT`, `HEALTH`,
`BENEFITS`, `DEPENDENTS`, `BANK`, `FIRST_DAY`), `label`, `help_text` (o "por que pedimos"), `kind` (`FORM_SECTION`,
`FILE`, `ACKNOWLEDGEMENT`, `GENERATED_DOCUMENT`), `document_type_code`, `required`, `sort_order`, `active`, `version`.
Tabela de ligação **`admission_requirement_contract_type`** (`requirement_id`, `employment_type`).
RLS: a policy precisa liberar as linhas da plataforma (`company_id IS NULL`) para leitura por todas as empresas —
**cuidado com o `FORCE`** (mesmo raciocínio da `DEC-RH-54`); testar.

**`admission_item`**
`id`, `company_id`, `admission_id`, `requirement_id`, `requirement_version`, `status`, `return_comment`,
`waive_reason`, `submitted_at`, `reviewed_by_membership_id`, `reviewed_at`; para aceites: `acknowledged_at`,
`acknowledged_ip`, `acknowledged_user_agent`, `acknowledged_document_id`. `UNIQUE (admission_id, requirement_id)`.

### 6.3 Ficha do colaborador (tabelas separadas)

> **[F]** Separar a ficha em tabelas. `JSONB` só para campos personalizados da empresa.

**`employee_record`** — ficha de registro, uma por vínculo.
`id`, `company_id`, `membership_id` (`UNIQUE`), `full_name`, `social_name`, `birth_date`, `cpf` (11 dígitos,
validado), `nationality`, `birthplace`, `marital_status`, `education_level`, `mother_name`, `pis_nis`, endereço
(`postal_code`, `street`, `number`, `complement`, `district`, `city`, `state`), `phone`, `personal_email`,
`emergency_contact_name`, `emergency_contact_phone`, `custom_fields` (`JSONB`), `updated_at`.

**`employee_sensitive_data`** — **dados sensíveis isolados** (LGPD art. 5º, II), uma linha por vínculo.
`id`, `company_id`, `membership_id` (`UNIQUE`), `race_color`, `has_disability`, `disability_type`, `updated_at`.
Acesso só `ADMIN`/`HR` (e contador no futuro); toda leitura gera auditoria. Coleta na v1 só se a rodada confirmar que o
contador precisa (decisão 8).

**`employee_bank_account`** — `id`, `company_id`, `membership_id`, `bank_code`, `branch`, `account_number`,
`account_type`, `pix_key`, `valid_from`, `valid_to`.

**`employee_dependent`** — `id`, `company_id`, `membership_id`, `full_name`, `birth_date`, `cpf`, `relationship`,
`for_income_tax`, `for_family_allowance`, `valid_from`, `valid_to`. **Cuidado:** dados de crianças — mínimo necessário.

Histórico de mudanças da ficha: pela `audit_log` (valor anterior e novo nos `details`), sem versionar cada tabela na v1.

## 7. Infraestrutura do núcleo

### 7.1 Eventos (outbox, `DEC-RH-56`)
| Evento | Quando | Quem reage |
|---|---|---|
| `AdmissionStarted` | Admissão criada | TI (reservar equipamento, futuro) |
| `AdmissionItemReturned` | Item devolvido | Notificação ao admitido |
| `AdmissionConcluded` | Conclusão | Mural, Início do gestor |
| `PersonHired` | Publicado pelo `hireCandidate` | Acessos (tarefas com prazo = início − 1 dia) |
| `AdmissionCancelled` | Cancelamento | Acessos/TI cancelam o que estava preparado |

### 7.2 Armazenamento de arquivos (`DA-08`)
- **[R]** Interface `FileStorage` no núcleo (`put`, `get`, `delete`), implementação **disco local** na v1, outra
  compatível com S3 depois. Custo zero.
- `storage_key` opaca (UUID), separada por empresa; nunca o nome original no caminho.
- **Nunca link público:** download só por endpoint autorizado que faz stream e registra auditoria.
- Upload: limite de tamanho, lista de tipos permitidos (PDF, JPEG, PNG, HEIC convertido), `sha256` calculado.
- Criptografia em repouso: v1 pela criptografia do disco do servidor; arquivo por arquivo depois (junto da seção 7.4).

### 7.3 Auditoria
- Ações auditadas: criar, ver dado sensível, enviar, aprovar, devolver, dispensar, gerar documento, exportar, concluir,
  cancelar, baixar arquivo.
- **Revisa a RI-20 do v2:** "papel sem `UPDATE`/`DELETE`" **não funciona** neste projeto — o app é dono das tabelas
  (mesmo achado da `DEC-RH-54`). Usar **gatilho `BEFORE UPDATE OR DELETE` que lança erro** em `audit_log`. O mesmo
  mecanismo vale para a imutabilidade de `document` (RI-19). Testar contra Postgres real.
- A auditoria nasce genérica (`entity_type`, `action`): o recrutamento (vaga criada, entrevista, aprovação) usa a mesma
  tabela quando chegar — **[F]** a vaga e o recrutamento ficam para depois.

### 7.4 Criptografia de dados sensíveis
- **[F]** Fica para um momento posterior. O desenho já prevê: colunas sensíveis isoladas em `employee_sensitive_data`
  (e CPF/dados bancários identificados), para ligar a criptografia **sem reestruturar tabelas**.
- **[R]** Implementação prevista: `AttributeConverter` JPA com AES-GCM e chave fora do banco (variável de ambiente;
  cofre no futuro). É pequena; pode ser antecipada se o fundador quiser.
- **Portão:** nenhum dado real antes de a criptografia estar ligada.

## 8. Retenção de documentos (`DA-07`)

> **[F]** Prazos trazidos pelo fundador em 2026-11-30. Todos ficam `PROPOSTA` até validação com contador ou jurídico
> (P-6). O sistema **calcula e sinaliza**; não apaga sozinho na v1.

| Tipo de documento | Prazo | Marco (`trigger`) | Base indicada pelo fundador |
|---|---|---|---|
| Contrato de trabalho e ficha/livro de registro | Permanente | `PERMANENT` | Fins previdenciários e comprovação de vínculo |
| Exame admissional (ASO) e prontuário clínico | 20 anos | `AFTER_TERMINATION` | NR-7 / Portaria MTb 3.214/1978 |
| Documentos pessoais e gerais (RG, CPF, comprovante de residência, certidões, termo de vale-transporte, acordo de horas) | 5 anos, mínimo de 2 após a rescisão | `AFTER_DOCUMENT_DATE` com `min_years_after_termination = 2` | Prescrição trabalhista (CF art. 7º, XXIX; CLT art. 11) |
| Declaração de dependentes (salário-família / IRRF) | 5 anos | `AFTER_BENEFIT_END` | Legislação previdenciária e tributária |
| Documentos de candidatos não contratados | Até o fim da finalidade, salvo consentimento para banco de talentos | `END_OF_PURPOSE` / `CONSENT` | LGPD arts. 15 e 16 |

Regras:
- `retain_until` é **calculado quando o marco acontece** (ex.: no desligamento, todos os documentos com
  `AFTER_TERMINATION` ganham data). Antes disso, fica vazio = "guardar enquanto ativo".
- Para "5 anos, mínimo de 2 após a rescisão": `retain_until = max(document_date + 5 anos, data_rescisão + 2 anos)`.
- **`legal_hold`**: suspende qualquer descarte (ex.: ação trabalhista). Só `ADMIN` liga e desliga, com motivo auditado.
- Rotina diária: marca `disposal_eligible_at` quando `retain_until` passou e `legal_hold = false`. O `ADMIN` revisa e
  aprova o descarte (apaga o arquivo do armazenamento, grava `disposed_at`, mantém a linha de metadados).
- Políticas versionadas por `valid_from`: se a lei mudar, documentos novos usam a nova; os antigos mantêm a sua.

## 9. Geração de documentos e pacote ao contador

- **[F]** Documentos da empresa nascem dos dados (é a parte mais valiosa). Na admissão: contrato de trabalho conforme o
  tipo, termo de compromisso de estágio, termo de responsabilidade de equipamento, ficha de registro.
- **[R]** Modelos em HTML com variáveis (motor de templates com licença permissiva, ex.: Thymeleaf — Apache 2.0) → PDF
  (biblioteca gratuita compatível com SaaS; decidir na rodada). Sempre gravar `template_version` e `data_snapshot`.
- Correção = novo documento com `supersedes_document_id`; o anterior nunca muda (RI-19).
- **Assinatura [R]:** v1 sem assinatura com validade jurídica própria. Termos internos: **aceite eletrônico simples**
  registrado no `admission_item` (data, IP, navegador, documento aceito). Contrato: assinado fora e enviado como
  `UPLOADED`, ligado ao gerado. Validar com jurídico.
- **Pacote ao contador (v1):** endpoint que gera um ZIP com os documentos aprovados e uma planilha (CSV) da ficha,
  **sem dados sensíveis por padrão**, com auditoria. Estado vai a `WITH_ACCOUNTANT`.

## 10. API (proposta)

Todas sob `/api/companies/{companyId}/...` (contexto de empresa + RLS), salvo indicação.

| Método e rota | Quem | Para quê |
|---|---|---|
| `POST /admissions` | `ADMIN`/`HR` | Iniciar (termos propostos + convite) |
| `GET /admissions?status=` | `ADMIN`/`HR` (`MANAGER`: só do departamento) | Listar com progresso |
| `GET /admissions/{id}` | `ADMIN`/`HR`/`MANAGER` | Detalhe (sensíveis ocultos) |
| `POST /admissions/{id}/items/{itemId}/approve` · `/return` · `/waive` | `ADMIN`/`HR` | Revisar item |
| `POST /admissions/{id}/documents/generate` | `ADMIN`/`HR` | Gerar documentos do pacote |
| `GET /admissions/{id}/export` | `ADMIN`/`HR` | ZIP para o contador |
| `POST /admissions/{id}/conclude` | `ADMIN`/`HR` | Concluir |
| `POST /admissions/{id}/cancel` | `ADMIN`/`HR` | Cancelar com motivo |
| `GET /my-admission` | Admitido | A própria admissão, por seções |
| `PUT /my-admission/sections/{section}` | Admitido | Salvar ficha da seção |
| `POST /my-admission/items/{itemId}/files` | Admitido | Enviar arquivo (multipart) |
| `POST /my-admission/items/{itemId}/acknowledge` | Admitido | Aceite de termo |
| `POST /my-admission/submit` | Admitido | Enviar para revisão |
| `GET /files/{fileId}` | Autorizado sobre o documento | Download por stream, auditado |
| `GET /documents/retention?eligible=true` · `POST /documents/{id}/dispose` · `PUT /documents/{id}/legal-hold` | `ADMIN` | Retenção |

DTOs explícitos (nunca entidades), validação com Bean Validation, erros pelo `ApiExceptionHandler`. Se a rodada aprovar
o springdoc-openapi, a API documentada alimenta os tipos do frontend.

## 11. Ordem de implementação (cada passo = um commit, testes verdes)

| Passo | Conteúdo | Testes |
|---|---|---|
| A0 | Rodada de decisões (seção 12) → `DEC-RH-59`+; documento no Mapa; fase no `CLAUDE.md` | — |
| A1 | Núcleo: `stored_file` + `FileStorage` (disco local) + download autorizado; `audit_log` com gatilho só de inserção + `AuditService` | Gatilho recusa `UPDATE`/`DELETE`; empresa A não baixa arquivo de B; download auditado |
| A2 | `retention_policy` (seed com a tabela da seção 8, `PROPOSTA`), `document_template`, `document` com gatilho de imutabilidade | Imutabilidade; cálculo de `retain_until` por `trigger` (unitário) |
| A3 | `admission_requirement` + ligação por tipo de contrato + seed padrão por seções | RLS de linhas da plataforma com `FORCE` |
| A4 | `admission`, `admission_item`, `AdmissionService` + máquina de estados pura + convite | Todas as transições (unitário); itens gerados pelo tipo; admitido só vê a própria |
| A5 | Ficha: `employee_record`, `employee_sensitive_data`, `employee_bank_account`, `employee_dependent` + endpoints por seção | Validação de CPF; sensível oculto para `MANAGER`; leitura sensível auditada |
| A6 | Upload por item + aceites | Tipo/tamanho recusados; `sha256`; aceite registra IP e navegador |
| A7 | Modelos + geração de PDF | `data_snapshot` e `template_version` gravados; correção cria novo documento |
| A8 | Exportação ZIP + conclusão (`hireCandidate` + `employment_contract` + outbox + retenção) + cancelamento | Conclusão bloqueada com item obrigatório pendente; contrato criado na mesma transação; eventos na outbox |
| A9 | Rotina de retenção + `legal_hold` + descarte aprovado | Elegibilidade; `legal_hold` bloqueia |
| A10 | Endpoints dos cards do Início | — |
| A11 | Frontend RH (simples): lista, assistente, detalhe por seções | Vitest |
| A12 | Frontend do admitido (simples, mobile first) | Vitest |
| A13 | Playwright: história completa (iniciar → aceitar convite → preencher → devolver → reenviar → gerar → exportar → concluir) | E2E Chromium + WebKit |

**Backend é o foco [F]:** bem feito, revisado pelo fundador passo a passo. **Frontend [F]:** simples, para refinar depois.

## 12. Decisões para a rodada (registrar como `DEC-RH-59`+)

1. **Vínculo do admitido:** `CANDIDATE` ao aceitar o convite e `hireCandidate` na conclusão (reaproveita o existente)
   **[R]**, ou `EMPLOYEE` desde o início com estado.
2. **Contrato na conclusão, termos propostos na admissão** (revisa a RA-06 do v2) **[R]**.
3. **Ficha em tabelas separadas; `JSONB` só para campos personalizados [F]**; o que vai para o perfil global da pessoa
   (com consentimento) fica para depois **[R]**.
4. **Checklist como dado** por tipo de contrato, padrão da plataforma, empresa pode acrescentar itens **[R]**.
5. **`DA-08`:** `FileStorage` com disco local na v1 **[R]**.
6. **`DA-07`:** retenção como dado, com a tabela da seção 8 como `PROPOSTA` **[F]**; sem descarte automático na v1 e com
   `legal_hold` **[R]**.
7. **Assinatura:** aceite simples para termos internos; contrato assinado fora na v1 **[R]** (jurídico).
8. **Dados sensíveis:** tabela isolada já **[F]**; coletar raça/cor e deficiência na v1 só se o contador precisar **[R]**.
9. **Criptografia:** depois **[F]**, com o portão "nenhum dado real antes" **[E]**.
10. **Motor de templates e biblioteca de PDF** com licença compatível com SaaS **[R]**.
11. **Exame admissional:** só envio do documento e data na v1 **[R]**.
12. **Auditoria e imutabilidade por gatilho** (revisa RI-19/RI-20 do v2) **[R]**.

## 13. Fora de escopo desta fase

Recrutamento e auditoria da vaga (depois, `DEC-RH-47`); Portal do contador e validação dentro do sistema; assinatura
eletrônica integrada; eSocial; OCR de documentos; integração com clínicas; reaproveitar dados do perfil global; mural da
empresa; inventário de TI e agente nos equipamentos (fases de TI).

## 14. Perguntas para contador e jurídico (somar à P-6)

- Lista de documentos exigidos por tipo de contrato na admissão.
- Prazos de retenção da seção 8.
- Se o Arktall precisa coletar raça/cor e deficiência ou se o contador coleta.
- Validade do aceite eletrônico simples para termos internos; forma de assinatura do contrato.
- O que o escritório precisa receber no pacote e em que formato.
