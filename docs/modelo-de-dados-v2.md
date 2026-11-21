# Arktall RH — Modelo de Dados (v2)

Nov 17, 2026 · @Abner dos Santos Levino

## 1. Objetivo, escopo e como ler este documento

Este documento define o modelo de dados da primeira versão do Arktall RH (Núcleo + Recrutamento) e é a base dos requisitos, das regras de negócio e dos casos de uso que virão nos próximos documentos.

- **Dentro do escopo:** identidade (pessoa, empresa, vínculo, departamento), entitlement por plano de assinatura (revisado em 2026-11-20, ver `docs/DECISOES-TECNICAS.md`), mensageria contextual e recrutamento (vaga, candidatura, funil).
- **Fora do escopo:** Admissão, Onboarding, Ponto e Folha (rascunho não revisado na seção 8), API e telas.

SGBD: PostgreSQL 16. O schema desta versão foi aplicado e testado contra um Postgres real, com 12 casos de integridade (violações barradas e usos válidos aceitos).

Como ler: as seções 2 e 3 explicam as decisões e o desenho; a 4 é o dicionário de dados (referência); a 5 dá um código a cada regra de integridade (RI para o banco, RA para a aplicação), e os documentos de regras de negócio e de casos de uso vão citar esses códigos; a 6 lista os índices; a 7 reúne o que só o fundador pode decidir.

## 2. Decisões de modelagem

O modelo gira em torno de uma ideia: a pessoa é global, e tudo que pertence a uma empresa passa pelo vínculo (membership) e carrega o `company_id`. As onze decisões abaixo sustentam isso e estão numeradas para serem citadas nos próximos documentos.

| ID | Decisão | Motivo | Alternativa descartada |
| --- | --- | --- | --- |
| DM-01 | Um único banco PostgreSQL, backend em monólito modular | Equipe de uma pessoa: evita o custo operacional de vários serviços | Microsserviços por módulo (reavaliar só se um módulo, como Folha, precisar escalar sozinho) |
| DM-02 | Multi-tenant lógico: banco compartilhado, `company_id` em toda tabela de negócio | Um só pipeline de migração, custo baixo e análise entre clientes possívelta o custo operacional de vários serviços | Banco por empresa (isolamento físico), só se um cliente específico exigir |
| DM-03 | Pessoa (`person`) global e vínculo (`membership`) por empresa | ta o custo operacional de vários serviços. Um login por indivíduo; a mesma pessoa pode ser funcionária numa empresa e candidata em outra | Uma conta separada por empresa |
| DM-04 | Candidato vira funcionário no mesmo registro de vínculo (muda `type`, ganha `role` e `start_date`) | Preserva o histórico da candidatura e não duplica pessoa nem vínculo | Criar um segundo vínculo na contratação |
| DM-05 | Chaves estrangeiras compostas `(id, company_id)` entre tabelas de negócio | O banco impede referência entre empresas, mesmo com erro no código | Validar só na aplicação |
| DM-06 | Regras de uma linha viram `CHECK`; regras que envolvem outra tabela ficam na aplicação | O banco garante o que consegue sem gatilhos | Gatilhos (triggers) para tudo: manutenção alta |
| DM-07 | Enums como `VARCHAR` + `CHECK`, valores em maiúsculas | Evoluir os valores por migration simples | `CREATE TYPE ... ENUM` |
| DM-08 | UUID como chave primária | Não expõe contagem de registros nem sequência | Inteiro sequencial |
| DM-09 | Instantes em `TIMESTAMPTZ` (UTC); datas civis em `DATE` (contratação, desligamento) | Evita ambiguidade de fuso; contratação é uma data, não um instante | `TIMESTAMP` sem fuso |
| DM-10 | Leitura de mensagem em tabela própria (`message_read_receipt`) | Funciona igual em conversa direta e em grupo | Coluna `read_at` na mensagem (só serve para conversa de duas pessoas) |
| DM-11 | Entitlement por plano de assinatura (`plan`/`subscription`), não por módulo individual (revisado em 2026-11-20, ver `docs/DECISOES-TECNICAS.md`) | Vender uma solução de RH por plano comercial; módulo passa a ser só organização interna do catálogo, não unidade vendida | `company_module` por módulo individual (descartado) |

## 3. Diagramas

Dois recortes do modelo: primeiro quem é quem, depois o que acontece dentro de uma empresa.

### Identidade e empresa

&#91;embedded content: identidade e empresa · 8 tabelas\]

A pessoa existe uma vez só, sem empresa; é o vínculo que a coloca dentro de uma empresa, e é nele que a contratação acontece.

### Recrutamento e mensageria

&#91;embedded content: recrutamento e mensageria · 6 tabelas\]

Vaga, candidatura, participação e mensagem apontam para o vínculo, então candidato e funcionário usam as mesmas tabelas.

## 4. Dicionário de dados

São 19 tabelas em quatro grupos. Em todas, `id` é UUID e chave primária (exceto onde a chave é composta, indicado), e «Obrig.» significa `NOT NULL`. As tabelas de negócio, ou seja, todas menos `person`, `refresh_token`, `module`, `feature`, `plan` e `plan_feature`, carregam `company_id`.

### Identidade e empresa

**company**: a empresa cliente.

| Coluna | Tipo | Obrig. | Significado e restrição |
| --- | --- | --- | --- |
| id | uuid | Sim | Chave primária |
| legal\_name | varchar(200) | Sim | Razão social |
| trade\_name | varchar(200) | Não | Nome fantasia |
| tax\_id | varchar(18) | Sim | CNPJ; único na plataforma |
| status | varchar(20) | Sim | `ACTIVE`, `SUSPENDED` ou `CANCELED`; padrão `ACTIVE` |
| created\_at, updated\_at | timestamptz | Sim | Auditoria |

**department**: hierarquia de filiais e departamentos dentro de uma empresa.

| Coluna | Tipo | Obrig. | Significado e restrição |
| --- | --- | --- | --- |
| id | uuid | Sim | Chave primária; `UNIQUE (id, company_id)` para as FKs compostas |
| company\_id | uuid | Sim | FK para `company` |
| name | varchar(150) | Sim | Nome do departamento |
| parent\_department\_id | uuid | Não | Departamento pai, da mesma empresa (FK composta); vazio = raiz (RI-11) |

**person**: perfil global, um por indivíduo na plataforma inteira.

| Coluna | Tipo | Obrig. | Significado e restrição |
| --- | --- | --- | --- |
| id | uuid | Sim | Chave primária |
| full\_name | varchar(200) | Sim | Nome completo |
| email | varchar(254) | Sim | Login; único sem diferenciar maiúsculas (RI-05) |
| password\_hash | varchar(100) | Sim | Hash da senha; a senha nunca é guardada |
| created\_at | timestamptz | Sim | Auditoria |

**refresh\_token**: permite renovar o acesso sem pedir a senha de novo.

| Coluna | Tipo | Obrig. | Significado e restrição |
| --- | --- | --- | --- |
| id | uuid | Sim | Chave primária |
| person\_id | uuid | Sim | FK para `person` |
| token\_hash | varchar(64) | Sim | SHA-256 em hexadecimal; único. O token em si nunca é guardado |
| expires\_at | timestamptz | Sim | Validade |
| revoked\_at | timestamptz | Não | Preenchido quando o token é usado ou revogado |
| created\_at | timestamptz | Sim | Auditoria |

**membership**: vínculo entre uma pessoa e uma empresa. É a tabela central do modelo (DM-03, DM-04).

| Coluna | Tipo | Obrig. | Significado e restrição |
| --- | --- | --- | --- |
| id | uuid | Sim | Chave primária; `UNIQUE (id, company_id)` |
| person\_id | uuid | Sim | FK para `person` |
| company\_id | uuid | Sim | FK para `company` |
| type | varchar(20) | Sim | `CANDIDATE` ou `EMPLOYEE` |
| role | varchar(20) | Não | `MEMBER`, `MANAGER`, `HR` ou `ADMIN`. Só funcionário tem papel (RI-01) |
| department\_id | uuid | Não | FK composta para `department` (mesma empresa) |
| job\_title | varchar(150) | Não | Cargo atual |
| start\_date | date | Não | Data de contratação; obrigatória para funcionário (RI-01) |
| end\_date | date | Não | Data de desligamento; vazio = vínculo ativo (RI-03, RI-04) |
| end\_reason | varchar(30) | Não | `RESIGNATION`, `DISMISSAL_WITH_CAUSE`, `DISMISSAL_WITHOUT_CAUSE`, `RETIREMENT`, `CONTRACT_END` ou `MUTUAL_AGREEMENT`; só existe com `end_date` (RI-02) |
| created\_at, updated\_at | timestamptz | Sim | Auditoria |
|  |  |  |  |

**department\_manager**: quais departamentos cada gerente gerencia (um gerente pode ter vários departamentos e um departamento, vários gerentes). Chave composta `(department_id, membership_id)`.

| Coluna | Tipo | Obrig. | Significado e restrição |
| --- | --- | --- | --- |
| department\_id | uuid | Sim | FK composta para `department` |
| membership\_id | uuid | Sim | FK composta para `membership`; deve ser funcionário com papel `MANAGER` (RA-01) |
| company\_id | uuid | Sim | Mesma empresa nos dois lados (RI-12) |

### Entitlement por plano (revisado em 2026-11-20 — ver `docs/DECISOES-TECNICAS.md`)

**module**: agrupamento organizacional do catálogo (menu/UI). Dado de referência, igual para todas as empresas.
Não participa mais da autorização (isso passou para `feature`; ver `RA-04` revisado na seção 5).

| Coluna | Tipo | Obrig. | Significado e restrição |
| --- | --- | --- | --- |
| id | uuid | Sim | Chave primária |
| key | varchar(50) | Sim | Identificador estável; único. Valores iniciais: `recruitment`, `admission`, `onboarding`, `time_clock`, `payroll` |
| name | varchar(100) | Sim | Nome para exibição |

**feature**: a capacidade controlável de fato — unidade de controle de acesso, mais fina que `module`. Dado de
referência, igual para todas as empresas.

| Coluna | Tipo | Obrig. | Significado e restrição |
| --- | --- | --- | --- |
| id | uuid | Sim | Chave primária |
| module\_id | uuid | Sim | FK para `module`; agrupamento só organizacional, não autoriza nada por si só |
| key | varchar(50) | Sim | Identificador estável; único (ex.: `recruitment.job_posting`, `payroll.payslip_generation`) |
| name | varchar(100) | Sim | Nome para exibição |

**plan**: o kit comercial vendido ao cliente. Dado de referência, igual para todas as empresas.

| Coluna | Tipo | Obrig. | Significado e restrição |
| --- | --- | --- | --- |
| id | uuid | Sim | Chave primária |
| key | varchar(50) | Sim | Identificador estável; único (ex.: `basic`, `platinum`, `enterprise`) |
| name | varchar(100) | Sim | Nome para exibição |
| reference\_price | numeric(12,2) | Não | Valor indicativo mostrado ao cliente na tela de opções; não cobra nada automaticamente — o valor real é negociado por contrato, fora do sistema |
| active | boolean | Sim | Padrão `true`; `false` descontinua o plano para novas assinaturas sem apagar o histórico de quem já contratou |

**plan\_feature**: quais features cada plano inclui. Dado de referência. Chave composta `(plan_id, feature_id)`.

| Coluna | Tipo | Obrig. | Significado e restrição |
| --- | --- | --- | --- |
| plan\_id | uuid | Sim | FK para `plan` |
| feature\_id | uuid | Sim | FK para `feature` |

**subscription**: qual plano cada empresa tem, com vigência no tempo — substitui `company_module`. Mesmo padrão
de `employment_contract` (seção 8): trocar de plano fecha a vigência atual e abre uma nova (RA-19), nunca
sobrepondo (RI-21), preservando o histórico completo.

| Coluna | Tipo | Obrig. | Significado e restrição |
| --- | --- | --- | --- |
| id | uuid | Sim | Chave primária |
| company\_id | uuid | Sim | FK para `company` |
| plan\_id | uuid | Sim | FK para `plan` |
| valid\_from | date | Sim | Data em que passou a valer; sempre a data em que o `platform_admin` executa a troca (RA-19) |
| valid\_to | date | Não | Vazio = assinatura vigente |
| status | varchar(20) | Sim | `ACTIVE` ou `CANCELED`; padrão `ACTIVE` |
| created\_by\_platform\_admin\_id | uuid | Sim | FK para `platform_admin`; quem executou a troca (RA-18) |
| created\_at | timestamptz | Sim | Auditoria |

**company\_feature\_grant**: concessão de uma feature a uma empresa fora do plano — cobre addon vendido à parte
e concessão administrativa (cortesia, negociação pontual) no mesmo mecanismo, distinguidos só por `type`.

| Coluna | Tipo | Obrig. | Significado e restrição |
| --- | --- | --- | --- |
| id | uuid | Sim | Chave primária |
| company\_id | uuid | Sim | FK para `company` |
| feature\_id | uuid | Sim | FK para `feature` |
| type | varchar(20) | Sim | `ADDON` ou `GRANT` |
| granted\_by | uuid | Sim | FK para `person`; geralmente o `platform_admin` |
| granted\_at | timestamptz | Sim | Quando a concessão começou a valer |
| expires\_at | timestamptz | Não | Vazio = sem prazo definido |
| revoked\_at | timestamptz | Não | Vazio = ainda ativa (mesmo padrão de `department_manager.unassigned_at`) |

**plan\_change\_request**: pedido de upgrade/downgrade feito pela própria empresa cliente, pelo botão de "ver
opções de plano". Não altera `subscription` por si só — só avisa o time, que efetiva a troca manualmente.

| Coluna | Tipo | Obrig. | Significado e restrição |
| --- | --- | --- | --- |
| id | uuid | Sim | Chave primária |
| company\_id | uuid | Sim | FK para `company` |
| requested\_by\_membership\_id | uuid | Sim | FK composta para `membership`; quem do lado do cliente pediu |
| requested\_plan\_id | uuid | Sim | FK para `plan`; o plano desejado |
| requested\_at | timestamptz | Sim | Quando o pedido foi feito |
| assigned\_to\_platform\_admin\_id | uuid | Não | FK para `platform_admin`; quem ficou responsável por atender |
| note | text | Não | Anotação livre sobre a conversa com o cliente |
| outcome | varchar(20) | Não | `CONVERTED`, `DECLINED` ou `NO_RESPONSE`; vazio = ainda em aberto |
| resolved\_at | timestamptz | Não | Quando o pedido foi encerrado |

### Mensageria

**conversation**: uma conversa. O tipo `CONTEXTUAL` é a conversa amarrada a uma entidade de um módulo (por exemplo, uma candidatura).

| Coluna | Tipo | Obrig. | Significado e restrição |
| --- | --- | --- | --- |
| id | uuid | Sim | Chave primária; `UNIQUE (id, company_id)` |
| company\_id | uuid | Sim | FK para `company` |
| type | varchar(20) | Sim | `DIRECT`, `GROUP` ou `CONTEXTUAL` |
| name | varchar(150) | Não | Usado em conversas `GROUP` |
| created\_at | timestamptz | Sim | Auditoria |

**conversation\_participant**: quem participa de cada conversa. Chave composta `(conversation_id, membership_id)`.

| Coluna | Tipo | Obrig. | Significado e restrição |
| --- | --- | --- | --- |
| conversation\_id | uuid | Sim | FK composta para `conversation` |
| membership\_id | uuid | Sim | FK composta para `membership` |
| company\_id | uuid | Sim | Mesma empresa nos dois lados (RI-09) |

**message**: uma mensagem enviada por um vínculo (não por uma pessoa solta).

| Coluna | Tipo | Obrig. | Significado e restrição |
| --- | --- | --- | --- |
| id | uuid | Sim | Chave primária; `UNIQUE (id, company_id)` |
| conversation\_id | uuid | Sim | FK composta para `conversation` |
| company\_id | uuid | Sim | Mesma empresa da conversa e do remetente (RI-10) |
| sender\_membership\_id | uuid | Sim | FK composta para `membership` |
| content | text | Sim | Texto; de 1 a 10.000 caracteres (RI-15, proposta) |
| sent\_at | timestamptz | Sim | Instante do envio |

**message\_read\_receipt**: quem leu cada mensagem. Chave composta `(message_id, membership_id)`.

| Coluna | Tipo | Obrig. | Significado e restrição |
| --- | --- | --- | --- |
| message\_id | uuid | Sim | FK para `message` |
| membership\_id | uuid | Sim | FK para `membership` |
| read\_at | timestamptz | Sim | Quando foi lida |

### Recrutamento

**job\_opening**: uma vaga.

| Coluna | Tipo | Obrig. | Significado e restrição |
| --- | --- | --- | --- |
| id | uuid | Sim | Chave primária; `UNIQUE (id, company_id)` |
| company\_id | uuid | Sim | FK para `company` |
| title | varchar(200) | Sim | Título da vaga |
| description | text | Sim | Descrição; padrão vazio |
| status | varchar(20) | Sim | `OPEN`, `PAUSED` ou `CLOSED`; padrão `OPEN` |
| created\_by\_membership\_id | uuid | Sim | Quem criou a vaga; FK composta para `membership` (RI-14) |
| created\_at, updated\_at | timestamptz | Sim | Auditoria |

**application**: uma candidatura a uma vaga. Serve tanto ao candidato externo quanto ao funcionário que se candidata a uma vaga interna, sem virar candidato nem ganhar um segundo vínculo.

| Coluna | Tipo | Obrig. | Significado e restrição |
| --- | --- | --- | --- |
| id | uuid | Sim | Chave primária |
| company\_id | uuid | Sim | FK para `company`; mesma empresa da vaga, do vínculo e da conversa (RI-06, RI-07, RI-13) |
| job\_opening\_id | uuid | Sim | FK composta para `job_opening` |
| membership\_id | uuid | Sim | FK composta para `membership`; vínculo `CANDIDATE` ou `EMPLOYEE` |
| conversation\_id | uuid | Não | Conversa contextual da candidatura; única (RI-13) |
| stage | varchar(20) | Sim | `NEW`, `SCREENING`, `INTERVIEW`, `DECISION`, `HIRED` ou `REJECTED`; padrão `NEW` |
| created\_at, updated\_at | timestamptz | Sim | Auditoria |

Restrição de tabela: `UNIQUE (job_opening_id, membership_id)` impede candidatura duplicada (RI-08).

## 5. Regras de integridade

O banco garante 15 regras (RI) e outras 7 só a aplicação consegue garantir (RA). A coluna Origem separa o que veio do documento de contexto do que esta revisão propõe; as propostas aguardam confirmação na decisão DA-06 (seção 7). A primeira entrega (admissão como ponte) acrescenta as regras RI-16 a RI-20 e RA-08 a RA-14 e amplia a RI-01 e a RA-06; elas estão na seção 8, ainda como proposta.

### Garantidas pelo banco

| ID | Regra | Mecanismo | Origem |
| --- | --- | --- | --- |
| RI-01 | Candidato não tem papel; funcionário tem papel e data de contratação | `CHECK` em `membership` | Contexto (papel); proposta (data obrigatória) |
| RI-02 | Motivo de desligamento só existe com data de desligamento | `CHECK` em `membership` | Contexto |
| RI-03 | O desligamento não é anterior à contratação | `CHECK` em `membership` | Proposta |
| RI-04 | No máximo um vínculo em aberto por pessoa e empresa; recontratar exige encerrar o anterior | Índice único parcial (`end_date` vazio) | Proposta |
| RI-05 | Um e-mail, um login, sem diferenciar maiúsculas | Índice único em `lower(email)` | Contexto |
| RI-06 | Candidatura e vínculo são da mesma empresa | FK composta `(membership_id, company_id)` | Contexto |
| RI-07 | Candidatura e vaga são da mesma empresa | FK composta `(job_opening_id, company_id)` | Contexto |
| RI-08 | Uma candidatura por vaga e vínculo | `UNIQUE (job_opening_id, membership_id)` | Contexto |
| RI-09 | Participante e conversa são da mesma empresa | FKs compostas em `conversation_participant` | Proposta (decorre de DM-05) |
| RI-10 | Mensagem, conversa e remetente são da mesma empresa | FKs compostas em `message` | Proposta (decorre de DM-05) |
| RI-11 | Departamento pai e departamento do vínculo são da mesma empresa | FKs compostas em `department` e `membership` | Proposta (decorre de DM-05) |
| RI-12 | Departamento e gerente de `department_manager` são da mesma empresa | FKs compostas | Proposta (decorre de DM-05) |
| RI-13 | Uma conversa por candidatura, da mesma empresa | `UNIQUE (conversation_id)` e FK composta | Contexto (unicidade); proposta (mesma empresa) |
| RI-14 | Quem cria a vaga é vínculo da mesma empresa | FK composta em `job_opening` | Proposta (decorre de DM-05) |
| RI-15 | Mensagem não vazia, com até 10.000 caracteres | `CHECK` em `message.content` | Proposta |
| RI-21 | Duas `subscription` da mesma empresa nunca têm vigência sobreposta | `EXCLUDE USING gist` com `daterange(valid_from, valid_to)` por `company_id` (extensão `btree_gist`), mesmo padrão da RI-16 | Proposta (revisão de entitlement, 2026-11-20) |

### Garantidas pela aplicação

| ID | Regra | Por que não fica no banco | Origem |
| --- | --- | --- | --- |
| RA-01 | O vínculo em `department_manager` deve ser funcionário com papel `MANAGER` | Envolve outra linha (`membership`); um gatilho custaria mais manutenção do que vale | Contexto |
| RA-02 | Conversa `CONTEXTUAL` só é criada pelo serviço do módulo dono, na mesma transação que grava a entidade (ex.: `application.conversation_id`); não existe endpoint público para criá-la | Depende do fluxo do módulo; risco baixo, custo de gatilho alto | Contexto |
| RA-03 | Candidato só participa de conversas contextuais da própria candidatura; conversas `DIRECT` e `GROUP` exigem funcionário | Regra de autorização, não de dados | Contexto |
| RA-04 | Uma `feature` só pode ser usada por empresa que a tenha pela assinatura vigente (`plan_feature` do `plan` da `subscription` ativa) ou por concessão direta (`company_feature_grant` ativa, não expirada e não revogada) — checado a cada uso, numa guarda própria, separada da checagem de empresa ativa e da permissão individual do usuário | Autorização por funcionalidade, checada a cada uso | Revisado (entitlement por plano, 2026-11-20) |
| RA-05 | Etapas finais da candidatura (`HIRED`, `REJECTED`) não mudam mais | Depende da etapa anterior (estado), não só da linha | Proposta |
| RA-06 | Ao contratar, o vínculo do candidato passa a `EMPLOYEE` no mesmo registro, com data de contratação | Orquestra duas tabelas na mesma transação | Contexto |
| RA-07 | Toda consulta é limitada ao `company_id` do vínculo ativo de quem está autenticado | Quem é o usuário vem da sessão, não do banco | Contexto (DM-02) |
| RA-18 | Só `platform_admin` executa criação, troca ou cancelamento de `subscription`; não existe endpoint de autoatendimento para a empresa cliente mudar de plano sozinha | Decisão comercial, não de dados | Revisão de entitlement, 2026-11-20 |
| RA-19 | Toda troca de plano (nova `subscription`) vale a partir do dia em que o `platform_admin` executa a ação — não existe agendamento para data futura | Não há ciclo de cobrança no sistema para calcular "fim de ciclo" | Revisão de entitlement, 2026-11-20 |
| RA-20 | Cancelar a assinatura vigente da empresa muda `company.status` para `CANCELED`, na mesma transação, bloqueando a empresa inteira | Orquestra duas tabelas; reaproveita o bloqueio por `company.status` já existente | Revisão de entitlement, 2026-11-20 |
| RA-21 | Um `plan_change_request` nunca altera `subscription` por si só; qualquer efetivação exige ação separada do `platform_admin` | Separa pedido de execução; evita automatizar a troca comercial | Revisão de entitlement, 2026-11-20 |

## 6. Índices

Os índices abaixo cobrem as consultas do primeiro produto: login, listagem de vagas, funil de candidatos e histórico de conversa. As chaves primárias e os `UNIQUE` já criam índice próprio e não aparecem aqui.

| Índice | Tabela e colunas | Para quê |
| --- | --- | --- |
| `ux_person_email` | `person (lower(email))` | Login por e-mail e garantia de RI-05 |
| `ux_membership_open` | `membership (person_id, company_id)` onde `end_date` é vazio | Garantia de RI-04 e busca do vínculo ativo da pessoa |
| `ix_membership_company` | `membership (company_id)` | Listar pessoas de uma empresa |
| `ix_refresh_token_person` | `refresh_token (person_id)` | Revogar todas as sessões de uma pessoa |
| `ix_participant_membership` | `conversation_participant (membership_id)` | Listar as conversas de quem está logado |
| `ix_message_conversation_sent` | `message (conversation_id, sent_at)` | Carregar a conversa em ordem, com paginação |
| `ix_job_opening_company_status` | `job_opening (company_id, status)` | Listar vagas abertas da empresa |
| `ix_application_job_stage` | `application (job_opening_id, stage)` | Montar o funil de uma vaga |
| `ix_application_membership` | `application (membership_id)` | Ver as candidaturas de uma pessoa |

Nenhum desses índices foi medido com volume real. Eles seguem o desenho das consultas; revise depois do primeiro uso verdadeiro, com `EXPLAIN`.

## 7. Decisões em aberto

O modelo funciona sem elas, mas cada uma muda o banco se for resolvida depois que houver dados reais. Marque conforme for decidindo.

- [ ] **DA-01 — Histórico de cargo.** Hoje `job_title` e `department_id` ficam no próprio `membership` e são sobrescritos em promoção ou transferência. Se o histórico importar (e para folha e relatórios importa), precisa de uma tabela de histórico de lotação. Antes do módulo de folha, no mais tardar.
- [ ] **DA-02 — Etapas do funil por empresa.** Hoje `application.stage` é uma lista fixa com `CHECK`. Empresas diferentes querem etapas diferentes; trocar para uma tabela de etapas por empresa é mais flexível, e mais caro de mudar depois.
- [ ] **DA-03 — Row Level Security no PostgreSQL.** Uma segunda barreira de isolamento entre empresas, além do `company_id` e das FKs compostas. Protege contra um erro de consulta esquecer o filtro, ao custo de configuração por conexão.
- [ ] **DA-04 — Mais de um papel por vínculo.** Hoje um vínculo tem um papel só. Quem é RH e gerente ao mesmo tempo não cabe. Permitir exige tabela de papéis do vínculo.
- [ ] **DA-05 — Quem vê o histórico entre empresas.** Como `person` é global, o histórico profissional e o motivo de desligamento atravessam empresas. Falta definir quem pode ver o quê, inclusive pela LGPD.
- [ ] **DA-06 — Confirmar as propostas desta revisão.** Limite de 10.000 caracteres por mensagem (RI-15) e etapas finais definitivas (RA-05), mais as regras marcadas como Proposta na seção 5.

## 8. Extensão da primeira entrega (v2, proposta)

Esta seção acrescenta ao modelo v1 o que a primeira entrega é (admissão como ponte, ver Visão e Engenharia de Software): o contador como vínculo externo, o contrato com vigência, o pacote de admissão, o motor de documentos e a trilha de auditoria. Tudo aqui é proposta: ainda não passou pelos testes de integridade das seções anteriores e só vira "adotado" depois deles. Com estas seis tabelas o modelo passa de 14 para 20 tabelas. Toda tabela nova de negócio leva `company_id` e FKs compostas, como em DM-05.

### 8.1 Alterações em tabelas e regras existentes

| Onde | Mudança | Motivo |
| --- | --- | --- |
| `membership.type` | Passa a aceitar `EXTERNAL`, além de `CANDIDATE` e `EMPLOYEE` | Contador como vínculo externo (ADR-09) |
| `membership.role` | Passa a aceitar `ACCOUNTANT`, usado só por vínculo `EXTERNAL` | RN-03, RN-05 |
| RI-01 (ampliada) | Candidato não tem papel; funcionário tem papel e data de contratação; `EXTERNAL` tem papel `ACCOUNTANT`, sem data de contratação e sem departamento | `CHECK` em `membership`, com os três tipos |
| RA-06 (ampliada) | Contratar também cria o contrato com vigência e abre o pacote de admissão, na mesma transação | RN-18 |
| `application.stage` | Lista fixa `NEW`, `SCREENING`, `INTERVIEW`, `DECISION`, `HIRED`, `REJECTED` na primeira entrega | Resolve a DA-02 provisoriamente (PA-08) |
| `job_title` em `membership` | Para funcionário, passa a vir da vigência atual do contrato; o campo não é mais a fonte da verdade | Evita duas fontes para o cargo (DA-01) |
| `subscription`/`company_feature_grant` | Nenhuma é criada automaticamente na criação da empresa (linha anterior deste quadro, sobre `company_module`, já estava superada pela decisão "company_module na criação da empresa", 2026-11-19, e pela revisão de entitlement de 2026-11-20) | PA-05 |

### 8.2 Novas tabelas

| Tabela | Para quê | Colunas principais |
| --- | --- | --- |
| `employment_contract` | Condições de trabalho de um funcionário, com vigência | `id`, `company_id`, `membership_id`, `job_title`, `salary_amount` (numeric 12,2), `weekly_hours`, `valid_from`, `valid_to` (vazio = em vigor), `created_by`, `created_at` |
| `accountant_invite` | Convite do administrador para o contador | `id`, `company_id`, `email`, `invited_by`, `token_hash`, `status` (`PENDING`, `ACCEPTED`, `REVOKED`, `EXPIRED`), `expires_at`, `membership_id` (preenchido ao aceitar), `created_at` |
| `admission_package` | Etapa de admissão de uma contratação | `id`, `company_id`, `membership_id`, `contract_id`, `status` (`OPEN`, `SUBMITTED`, `RETURNED`, `VALIDATED`), `personal_data` (JSON da ficha), `return_comment`, `validated_by`, `validated_at`, `created_at` |
| `document_template` | Modelo de documento versionado | `id`, `code`, `version`, `name`, `body`, `active`, `created_at`; `company_id` vazio para modelo da plataforma |
| `document` | Documento gerado ou enviado, imutável depois de criado | `id`, `company_id`, `membership_id`, `package_id`, `template_id`, `template_version`, `origin` (`GENERATED`, `UPLOADED`), `content` ou `storage_key`, `data_snapshot` (JSON), `supersedes_document_id`, `retain_until`, `created_by`, `created_at` |
| `audit_log` | Trilha de auditoria só de inserção | `id`, `company_id`, `actor_person_id`, `actor_membership_id`, `action`, `entity_type`, `entity_id`, `details` (JSON), `occurred_at` |

### 8.3 Regras de integridade novas

| ID | Regra | Mecanismo |
| --- | --- | --- |
| RI-16 | Dois contratos do mesmo vínculo nunca têm vigência sobreposta | `EXCLUDE USING gist` com `daterange(valid_from, valid_to)` por `membership_id` (extensão `btree_gist`) e `CHECK` de `valid_to` posterior a `valid_from` |
| RI-17 | Salário não é negativo e a jornada é maior que zero | `CHECK` em `employment_contract` |
| RI-18 | Cada contrato tem um único pacote de admissão, da mesma empresa | `UNIQUE (contract_id)` e FK composta |
| RI-19 | Documento gerado não muda depois de criado; correção cria outro que aponta para o anterior | Gatilho que recusa `UPDATE` em `content`, `data_snapshot` e `template_version`; FK composta para a empresa |
| RI-20 | A trilha de auditoria só recebe inserções | Papel da aplicação sem permissão de `UPDATE` e `DELETE` em `audit_log` |

### 8.4 Regras garantidas pela aplicação

| ID | Regra | Por que não fica no banco |
| --- | --- | --- |
| RA-08 | Vaga que não está aberta não recebe candidatura | Depende do estado de outra tabela |
| RA-09 | Vaga só é fechada sem candidaturas em andamento | Olha várias linhas e exige a escolha do RH |
| RA-10 | O contador só acessa a empresa enquanto tem convite aceito e não revogado; contrato e remuneração são vistos só por quem a RN-07 permite | Autorização por papel e tipo de vínculo |
| RA-11 | O pacote só vai a `VALIDATED` com os documentos exigidos e a validação do contador; devolvido, volta a ser preenchido | Fluxo de estados com regras de quem pode agir |
| RA-12 | Ao gerar um documento, a aplicação guarda a versão do modelo e uma cópia dos dados usados | Orquestra leitura e escrita em tabelas diferentes |
| RA-13 | Reservada: gerente designado de um departamento não perde o papel nem o vínculo antes de deixar a gerência | Departamentos estão fora da primeira entrega |
| RA-14 | Ao criar uma nova vigência, a aplicação encerra a anterior na véspera, na mesma transação | Orquestra duas linhas; a RI-16 só impede o erro, não o conserta |

### 8.5 Índices novos

| Índice | Tabela e colunas | Para quê |
| --- | --- | --- |
| `ix_contract_membership_valid` | `employment_contract (membership_id, valid_from)` | Achar o contrato em vigor numa data |
| `ix_invite_company_status` | `accountant_invite (company_id, status)` | Listar convites da empresa |
| `ix_package_company_status` | `admission_package (company_id, status)` | Fila de validação do contador |
| `ix_document_package` | `document (package_id)` | Documentos de um pacote |
| `ix_audit_company_time` | `audit_log (company_id, occurred_at)` | Consultar a trilha por empresa e período |

### 8.6 Decisões em aberto afetadas

| Decisão | Efeito da primeira entrega |
| --- | --- |
| DA-01 | Resolvida para cargo, salário e jornada pelo `employment_contract`; histórico de departamento continua em aberto e fora da v1 |
| DA-02 | Etapas fixas na primeira entrega; tabela de etapas por empresa fica para depois |
| DA-03 | Proposta de decidir agora a favor de usar RLS (ADR-14) |
| DA-05 | Ganha um caso novo: o contador vê o pacote de várias empresas, mas só de cada uma por vez, com o vínculo daquela empresa |
| DA-07 (nova) | Prazos de retenção de cada tipo de documento (`retain_until`), a confirmar com contador ou advogado (PA-11) |
| DA-08 (nova) | Onde ficam os bytes dos documentos enviados (`storage_key`): banco, disco ou armazenamento de objetos |

## 9. Módulos futuros (rascunho sem revisão)

Esta seção é um esboço do que viria depois da primeira entrega. Não passou pelos testes de integridade e não deve ser lida como parte do modelo. As tabelas `document_template` e `document` da linha "Admissão e documentos" abaixo já foram detalhadas na seção 8.

| Módulo | Tabelas esboçadas |
| --- | --- |
| Admissão e documentos | `document_template`, `document` |
| Onboarding | `onboarding_plan`, `onboarding_task`, `onboarding_task_progress`, `learning_resource`, `system_access`, `membership_system_access` |
| Ponto | `time_entry` |
| Folha e benefícios | `payroll_run`, `payslip`, `benefit`, `membership_benefit` |

Observações para quando chegar a hora:

- Toda tabela nova leva `company_id` e FKs compostas, como em DM-05.
- `document.status = signed` registra um estado, não dá validade jurídica de assinatura. Assinatura com valor legal precisa de serviço próprio.
- Folha de pagamento tem o maior risco legal de tudo o que está aqui (cálculo, encargos, eSocial). Exige estudo próprio antes de qualquer tabela.
