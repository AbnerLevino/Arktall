# claudedoc.md — Passagem de contexto do Arktall (atualizado em 2026-12-05)

> **Único documento de status do projeto, com dois usos:**
> 1. **Próxima sessão de trabalho:** leia `CLAUDE.md` inteiro e depois este arquivo. **Ponto exato de retomada: seção 6.**
> 2. **Colocar outra IA no contexto:** copie a partir da linha `---` abaixo e cole como primeira mensagem.
>
> Em conflito, valem `CLAUDE.md` e `docs/DECISOES-TECNICAS.md`. **Atualize este arquivo ao fim de todo passo.**
> (Até 2026-11-29 havia também um `docs/PROMPT-CONTEXTO-IA.md`; ele foi fundido aqui para não termos dois resumos.)

---

Você vai trabalhar no **Arktall**, produto da **Arktall**, empresa do fundador, que desenvolve sozinho. O repositório
é `AbnerLevino/Arktall` (privado), na pasta local `~/Arktall` no Fedora (máquina principal) e
`C:\Users\abner.levino\dev\Arktall` no Windows (`DEC-RH-62`). Repositório e pastas renomeados para "Arktall" em 2026-11-30 (P-3, `DEC-RH-72`).

## 1. Como trabalhar

- Converse em **português**, com tom amigável, preciso e detalhado. O fundador é engenheiro de software de nível
  intermediário: não explique o básico, foque no que não é trivial. Ao citar uma função, tipo, tabela ou componente, diga
  numa frase curta o que ele faz. Dê **feedback direto e sincero**.
- **Uma decisão só existe se estiver escrita.** Nunca assuma uma regra que não esteja nos documentos: pergunte. Rodada
  curta de decisão antes de cada fase ou etapa, registrada em `docs/DECISOES-TECNICAS.md`. Itens `PROPOSTA` não viram
  código sem confirmação.
- Antes de mudar código, explique **o quê** e **por quê**. Depois, entregue um **changelog** (o que mudou, por quê, em qual
  arquivo). **Não gere projeto ou código inteiro sem o fundador pedir.**
- **Cada passo = um commit** com a descrição de cada arquivo. Testes verdes antes: `systemctl --user start podman.socket`
  e `cd apps/api && ./mvnw verify`. **Envio ao GitHub só com o ok do fundador.**
- Peça confirmação antes de alterar migrations, `shared/authorization/`, `identity/session/`, `identity/authentication/`,
  `pom.xml`, `application*.yml`, as seções de decisões do `CLAUDE.md`, e qualquer coisa com segredos ou custo.
- Ao fim de cada passo: atualize o status no `CLAUDE.md`, este arquivo e as decisões tomadas.
- Se o fundador disser **"leitura"**, ele quer a explicação didática das etapas, não só a tabela. Proteja o foco: a visão
  grande orienta a arquitetura, a entrega é o recorte da fase atual.

## 2. O que é o sistema

O Arktall é **um sistema único para a empresa inteira**. Um **núcleo** comum (organização, pessoas, identidade,
permissões, eventos, conversas) e **módulos** por cima: RH (primeiro), Acessos, TI, Chamados internos, Desk e, no futuro,
Projetos, Lousa, área de trabalho completa e BI. A tese: **a empresa usa só o Arktall**, com tudo integrado de verdade.

- **Público inicial:** software houses de 15 a 100 pessoas, atendendo **todos os setores** delas, não só os devs.
- **Diferencial:** **a pessoa é o gatilho.** Admitir, realocar e desligar alguém dispara o que cada módulo precisa fazer
  (acessos, equipamentos, tarefas), com histórico e auditoria. O RH usa a pessoa; não é dono dela.
- **Acessos:** o Arktall é a fonte da verdade sobre quem acessa o quê. Duas camadas: dentro do Arktall e nos sistemas
  externos da empresa. Três modos: manual guiado, automático via API com a conta que o cliente já paga, e no futuro login
  pelo Arktall. **Primeiro conector: GitHub.**
- **Módulo = um sistema** (RH, Acessos, Desk…), não um produto. **Feature = funcionalidade dentro de um módulo.** O núcleo
  não é módulo e nunca é vendido à parte. Feature que cruza módulos pertence a quem executa (ação → reação).
- **Custo zero com terceiros** sem aprovação do fundador. Sem e-mail próprio. Cobrança fora do sistema.
- **O que vende agora:** admissão + Acessos + TI. **O recrutamento vem depois** (a modelagem do candidato já existe e fica).
- **Demo-alvo do MVP:** admissão → acessos no primeiro dia → realocação → desligamento seguro com comprovante.

## 3. Stack e convenções

Java 21, Spring Boot 3.3.4, PostgreSQL 16, Flyway, JJWT, BCrypt. Monólito modular, pacote raiz **`com.arktall`**
(`identity/`, `platform/`, `company/`, `membership/`, `shared/`, `demo/`). Telas em `apps/ui` (npm workspaces):
React 19 + TypeScript + Vite, Tailwind 4, Radix, React Router, TanStack Query e MSW (dados simulados enquanto o backend
das telas não existe — `DEC-RH-59`); Tauri 2 como moldura desktop depois (passo 5), mesma API. Tema escuro com a paleta
do fundador, fonte Instrument Sans e raios por elemento, tudo em tokens no `apps/ui/src/index.css` (`DEC-RH-61`). Código e banco em inglês. UUID como PK; `TIMESTAMPTZ` para
instantes e `DATE` para datas; enum como `VARCHAR` + `CHECK`; FKs compostas `(id, company_id)`; **RLS com `FORCE` em toda
tabela de negócio** como defesa em profundidade; histórico só de acréscimo; regras de Postgres testadas contra Postgres
real (Testcontainers), nunca H2. Migrations editáveis até o deploy zero. Nas telas: **"colaborador"** como termo geral,
nunca "vínculo"/"membership"; "funcionário" só para CLT e aprendiz.

## 4. O que já foi feito

- **Etapa 1 (núcleo):** pessoa, sessão e autenticação; empresa, departamentos e gestores; vínculo pessoa ↔ empresa
  (`membership`, com `CANDIDATE`/`EMPLOYEE` e papéis `MEMBER`/`MANAGER`/`HR`/`ADMIN`) e seu histórico; `platform_admin`;
  autorização por requisição (`CompanyContext`, `@RequireRole`); RLS por empresa (`CompanyRlsFilter`).
- **MVP-1, passo 1:** busca de empresas no Painel, lista de pessoas, CORS para o app desktop e dados de demonstração.
- **2026-11-29, Fase 0** (commits `71005aa`, `cc37011`, `0b7cdd8`, `f708a1e`; **71 testes verdes**):
  - nova direção registrada (`CLAUDE.md` reescrito, notas de topo nos docs antigos);
  - rodada de decisão `DEC-RH-46`…`58` em `docs/DECISOES-TECNICAS.md`;
  - planejamento de contratos em `docs/CONTRATOS-E-PROCESSOS-DP.md`;
  - **rename** de `com.arktall.rh` para `com.arktall` (artefato e banco `arktall`);
  - comando de retomada `/arktall` (ou a palavra "arktall").
- **2026-11-30:** `docs/PROMPT-CONTEXTO-IA.md` fundido neste arquivo; "Mapa dos documentos" no `CLAUDE.md`.
- **2026-11-30, telas adiantadas (`DEC-RH-59`…`62`):** `apps/ui` criado com a **casca da área de trabalho** e dados
  simulados (MSW). Um **manifesto de apps** (`shell/apps.ts`) monta tudo: barra de apps flutuante (núcleo, "Apps" com RH
  e Acessos em breve, Painel Arktall para `platform_admin`), que abre com o mouse mostrando os nomes e desfocando o fundo;
  navegação lateral flutuante com seletor de empresa (só com mais de uma); **Início** com cards de atenção calculados por
  uma função pura testada (departamento sem gestor, pessoa sem departamento, empresa sem RH); Pessoas, Departamentos,
  Empresa, visão do RH, Painel e área pessoal. No modo simulado, o avatar troca a pessoa logada (quatro casos de teste).
  Identidade: tema escuro, paleta do fundador, Instrument Sans, raios por elemento. 5 testes verdes, lint limpo.
  **Lacunas da API** que a casca mostrou: `GET /api/me`, leitura dos gestores de departamento, nome na lista de membros.

- **2026-11-30, fase Admissão inteira** (spec `docs/ADMISSAO-TECNICO.md`, decisões `DEC-RH-65`…`71`; commits
  `f58b9cc`…`6707963`; **123 testes de backend, 19 de front e 3 E2E verdes**):
  - **Pré-requisitos:** 0.6 (`changeRole` transacional), 0.5 (P-1 pela função `my_memberships` + `GET /api/me`, que
    adiantou o 1b), 0.8 (`employment_contract` com vigência, `planned_end_date`, matriz em `CHECK`, `CONTRACT_CHANGE`),
    **convite por link** (token com a empresa embutida, só o hash no banco) e **outbox** (passo 2.1) com
    `CompanyScopedRunner` (rotinas empresa por empresa).
  - **Núcleo:** `stored_file` + `FileStorage` em disco local + download autorizado e auditado; `audit_log` só de
    acréscimo por gatilho; `retention_policy` (seed `PROPOSTA`), `document_template` (6 modelos de demonstração),
    `document` imutável por gatilho; geração de PDF (Thymeleaf + openhtmltopdf); rotina de retenção, guarda legal e
    descarte aprovado.
  - **Admissão:** catálogo de exigências por seção e tipo de contrato; `admission`/`admission_item` com máquina de
    estados pura; ficha em 4 tabelas (sensíveis isolados, leitura auditada); formulários, arquivos e aceites do
    admitido; revisão item a item; pacote ZIP ao contador; conclusão numa transação (`hireCandidate` + contrato +
    eventos); cancelamento; cards do Início.
  - **Telas:** RH › Admissões (lista, assistente, detalhe), tela do admitido mobile first, `/convite/:token`, cards do
    Início; mocks MSW com estado no formato exato da API; Playwright com a história completa (Chromium desktop e celular).
  - **Corrigido no caminho:** o `CompanyRlsFilter` transformava qualquer erro de serviço transacional em 500
    (`UnexpectedRollbackException`); agora desfaz limpo e devolve o status certo.
  - **Reorganização dos pacotes (`DEC-RH-73`):** em cada assunto, `web/` (controllers), `web/dto/` (um record por
    arquivo), `exception/`, e o domínio na raiz; `X/X` virou `X`; **ArchUnit** trava as regras no build
    (`ArchitectureTest`, 8 regras). **131 testes de backend.**
  - **Ajustes depois do uso pelo fundador (mesma noite):** convite no modo simulado travava com 403 "outro e-mail"
    (a página do convite não tem o menu de pessoas): agora oferece "entrar como a pessoa convidada" (`590d9f5`);
    tela do admitido no computador com painel de progresso fixo à direita, na linha da primeira seção, campos em duas
    colunas, obrigatórios com "*", máscaras (CPF, CEP, celular, PIS), UF e banco em listas e erro por campo com as
    mesmas regras do backend (`c2fa70b`). **5 E2E verdes.**

- **2026-12-01, telas da admissão reorganizadas pelo uso do fundador (`DEC-RH-74`, só front):** modo simulado com
  pessoa por aba (`?persona=<id>`) e estado compartilhado entre abas, para ver RH e admitido ao mesmo tempo
  (`23efedc`); detalhe do RH com card **Vaga** compacto, **Ficha** (resumo numa linha + itens) e **Documentos** na
  linha inteira com **lista selecionável e visualização do arquivo** (PDF/imagem, "Confira com a ficha", Aprovar/⋯ no
  painel, segue para o próximo); histórico como rodapé; ações secundárias no menu "⋯"; tela do admitido com o card Vaga,
  três grupos e item que fecha sozinho ao salvar; PDFs de demonstração válidos; logo novo na barra de apps (símbolo
  vetorizado; aberta, ARKTALL + SOFTWARE) e no ícone da aba, arquivos em `apps/ui/public/brand/`.

**Achados da análise do código que mudaram o plano** (vale lembrar antes de mexer):
- **`AFTER_COMMIT` × RLS:** o `CompanyRlsFilter` aplica `app.current_company_id` só dentro da transação da requisição. Um
  listener `AFTER_COMMIT` rodaria sem esse contexto e falharia fechado. Daí a proposta de outbox (`DEC-RH-56`).
- **`SECURITY DEFINER` × `FORCE`:** o app (`arktall_app`) é dono das tabelas, sem `BYPASSRLS`, e o `FORCE` aplica o RLS ao
  dono. Uma `SECURITY DEFINER` simples voltaria vazia. Vale também para a `company_has_feature` do `DEC-RH-17`.
- **Papéis:** os papéis atuais cobrem o Acessos v1 **menos** cadastrar sistemas, montar pacotes e conectar o GitHub App, e
  `MembershipRole` tem um valor só por vínculo. Daí a proposta de "administrador do módulo" (`DEC-RH-58`).

## 5. Decisões importantes e pendências

- **Plano do RH/DP (`DEC-RH-75`, `PROPOSTA`, 2026-12-03):** `docs/PLANO-RH-DP.md`. Rodada pendente: **P-10**.

- **Contratos (`DEC-RH-53`):** o tipo (CLT, experiência/prazo determinado, aprendiz, estágio, temporário, PJ), a vigência,
  a data de fim e o **motivo de término** moram no **`employment_contract`** com vigência, não no vínculo. Um `CHECK` no
  contrato amarra motivo × tipo. **O que a lei fixa o sistema impõe; a política da empresa ela configura.** A matriz é
  **provisória** até a validação com contador.
- **P-1 (`DEC-RH-54`):** para listar os vínculos da própria pessoa, uma **função do banco** liga `app.current_person_id`,
  lê e desliga, com uma policy nova em `membership`. Nenhum código Java mexe nessa configuração (teste de salvaguarda).
- **Admissão (`DEC-RH-65`…`71`):** fase própria antes do Acessos; admitido entra como `CANDIDATE` por **link de convite**
  e vira `EMPLOYEE` na conclusão; contrato nasce na conclusão; ficha em tabelas separadas com sensíveis isolados;
  checklist como dado; arquivos em disco local; retenção como dado (`PROPOSTA`); aceite simples; PDF por Thymeleaf +
  openhtmltopdf; auditoria e imutabilidade por gatilho; outbox confirmada (`DEC-RH-56`); rotinas empresa por empresa.
- **Propostas ainda não confirmadas:** `DEC-RH-57` (nunca chamar API externa dentro de transação), `DEC-RH-58` (pacote
  de acessos = função + nível + projeto; administrador do módulo como concessão separada).

**Pendências do fundador:**
- **P-5:** conversar com 3–4 software houses.
- **P-6:** validar a matriz de contratos com contador.
- **P-7:** confirmar `DEC-RH-57` (a `56` foi confirmada no `DEC-RH-68`).
- **P-8:** rodada da Fase 2 sobre o `DEC-RH-58`.
- **P-9 (média):** rodada do **modelo de dados de plataforma**: um banco só, núcleo completo, peças compartilhadas, mapa
  por módulo e regras de integração (detalhe no `CLAUDE.md`, seção 7). **Adiada (`DEC-RH-65`)**: agora registra o que a
  admissão criou e desenha o resto em volta.
- **Admissão — antes de dado real (portão da §2 do `ADMISSAO-TECNICO.md`):** criptografia dos dados sensíveis (CPF,
  banco, `employee_sensitive_data` — `AttributeConverter` AES-GCM), validação da retenção e dos documentos exigidos com
  contador/jurídico (perguntas na §14 do documento), revisão jurídica dos 6 modelos de documento.
- **Admissão — evoluções pedidas pelo fundador:** forma melhor de o admitido entrar (o link é provisório, `DEC-RH-67`);
  envio do convite por e-mail; **mural** simples a partir dos eventos da outbox.
- **Admissão — técnico:** ligar as telas no backend real (falta o login, `features/auth`) e então o E2E contra o
  backend; WebKit no E2E (o Fedora não tem as bibliotecas da build do Playwright: rodar no CI Ubuntu ou macOS); convite
  de equipe (`TEAM`) da Fase 1 passo 3 reaproveita a `company_invite`; `X-Forwarded-For` para o IP do aceite atrás do
  Caddy; catálogo de funções (`DEC-RH-58`) para a admissão usar `job_function_id`.
- **Exportar (`DEC-RH-63`/`64`):** hoje exporta Pessoas e Departamentos em Excel pela pílula da casca; a evolução
  planejada (pacotes para o contador, dados para análise/Power BI, auditoria de acessos, dados do titular pela LGPD,
  agenda `.ics`, exportação completa ao sair, API/webhooks) está guardada no `DEC-RH-64` para implementar depois.
- Também em aberto: **contraste dos botões** (branco sobre o primary dá 3,6:1, `DEC-RH-61`) e **atualizar o Spring Boot
  3.3.4**, cuja linha saiu do suporte gratuito (mexe no `pom.xml`).

## 6. Próximo passo (ponto exato de retomada)

**2026-12-05 — rajada das fatias 2 a 5 da fase "Caminho do RH" (`b4dc49b`, `7f5acd9`, `269a75f`, `2c8b94c` e o
commit da fatia 5; nada enviado ao GitHub). Vale mais que tudo abaixo.** Correção da rodada: **combo = pacote por tipo
de contrato** (`DEC-RH-100` corrigido), cargo em lista (dropdown) com nível separado, devolução avisada no Arktall +
mensagem pronta + evento (`DEC-RH-110`), registro como tarefa do RH com recibo (`DEC-RH-111`).
- **Fatia 2:** V23 (`contract_step_rule`, `company_contract_setting`, `job_position`); RH › Configurações (combos e
  cargos). **Fatia 3:** V24 (`admission_group`); assistente Contrato → Termos → Lotação → Pessoas → Revisão, pessoa ou
  turma (tudo ou nada). **Fatia 4:** V25; conferência ao chegar, tela de foco (A/D), devolução em lote com
  `AdmissionItemsReturned` e mensagem Thymeleaf (`templates/mail/items-returned.html`), anexo do RH com origem.
  **Fatia 5:** V26 (`task`, `admission_medical_exam`), `core/task/` (primeira peça de tarefa do núcleo, `GET /tasks`),
  `AdmissionStepService`: ASO só aprova com apto; ninguém assina sem apto (NR-7); documento gerado só aprova depois do
  aceite da pessoa ("Li e aceito") ou cópia assinada anexada; envio ao contador abre a tarefa S-2200 com prazo da
  véspera; concluir exige o recibo; reabrir cancela a tarefa.
- **Ficou de fora (honesto):** o detalhe da admissão ainda não é um PathPage com etapas clicáveis — usa o layout
  atual + `JourneySteps` + tela de foco + painel de exame/registro (`StepsPanel.tsx`). Entra com a fatia 7 (quadro).
- Testes: backend 174, telas 47, E2E 8 (2 pulados do WebKit), lint e build limpos.

**Ao retomar:** pedir o ok para enviar os commits; depois **fatia 6 (Primeiro dia)**, que reaproveita a `task` do
núcleo (novo `kind` no CHECK da V26 — migration, pedir confirmação).

**2026-12-05 — plano de implementação do RH (`DEC-RH-99`…`109`). Vale mais que tudo abaixo desta seção.** O fundador
fechou o como construir: a admissão vira **caminho por tipo de contrato** (etapas fixas no código, aplicação, travas e
prazos como dado; PJ sem exame nem registro, estágio com TCE, exame em paralelo com a coleta e assinatura só com ASO
apto), **cargo** no núcleo + **modelo de admissão** (combo por cargo e contrato), **turma** (várias admissões
contratadas de uma vez, cada uma com o seu caminho), **`task` no núcleo**, **Primeiro dia** como pedido de requisitos,
**acompanhamento** para todos os contratos (PJ avaliado pela entrega), **Início com cards vivos** no lugar de uma área
"Hoje" (receio do fundador de tela morta), **notebook em degraus** (script de uso único → MDM do cliente → agente
próprio com investimento de segurança) e **fatias com mock completo e backend pronto para ativar**.
Também em 2026-12-05: Testcontainers 1.21.4 no `pom.xml` para o CI voltar a rodar (`2c0f0eb`, registrado na
`DEC-RH-79`) e os commits de 03 e 04/12 enviados ao GitHub.

**Ao retomar:** seguir a fase "Caminho do RH" do `CLAUDE.md`, fatia a fatia (cada fatia: telas sobre o mock + backend
da mesma fatia, migrations só com confirmação). **Fatia 1 concluída** (2026-12-05): a resposta da admissão traz
`journey` (etapas que se aplicam ao tipo de contrato, estado, com quem, prazo, trava, `next`), calculado por
`admission/JourneyCalculator.java` e espelhado no mock por `features/admission/journey/calculate.ts` com os mesmos 13
casos; `JourneySteps` + `NextActionBar` no detalhe da admissão; tipos de página em `components/page/PageTypes.tsx`.
Exame e assinaturas vêm do catálogo (já é dado); proposta e registro ficam no código até a fatia 5, que cria o seed
versionado (migration, pedir confirmação). Hoje o RH só confere depois do envio total; a fatia 4 tira essa trava
(`DEC-RH-91`). **Próximo: fatia 2** (cargos e modelos de admissão; tem migration).

**2026-12-03/04 — rodada da experiência do RH/DP (`DEC-RH-85`…`98`, commits `6cee983`, `e81bb83` e o desta
atualização; nada enviado ao GitHub).** O fundador avaliou que o backend da admissão é bom mas as telas não guiam o
caminho (cards empilhados, a mesma moldura em tudo) e sentiu o produto perder valor; a conversa virou um redesenho do
fluxo. O que ficou decidido, em ordem de uso:
- **Entrada:** admissão nasce do funil de vagas (Fase 4) ou manual (`85`). **Foco:** RH/DP e núcleo antes do Acessos,
  com o risco registrado (`86`).
- **Convite:** o RH confirma e o e-mail sai na hora pela conta que a empresa conectar (Workspace, 365, Gmail ou
  Outlook pessoal), com prévia sem dado pessoal; a empresa cria o acesso e a pessoa só ativa, com senha só dela
  (`89`).
- **Caminho:** Proposta → Coleta → Exame → Assinaturas → Registro → Primeiro dia, puxado pela data de início;
  lembretes sem ação automática; rascunho no servidor (`90`). **O RH trabalha pela pessoa, do começo ao fim; o painel
  é a porta e o lugar para onde ele volta quando o caminho trava** (`97`, revisa o `95`).
- **Conferência:** tela de foco, checklist configurável, devolução em lote num e-mail só, RH corrige digitação com
  auditoria (`91`).
- **Documentos:** modelos editáveis por blocos com a marca da empresa (`87`, `92`); editor estilo Canva guardado para
  peças visuais. **Assinatura:** eletrônica própria do Arktall como padrão (`98`, proposta: selo com e-CNPJ da Arktall
  precisa de aprovação de custo) e gov.br como opção (sem API para empresa privada: baixa, assina, envia, o Arktall
  valida).
- **Registro:** "responsável pelo registro" é um papel (contador de fora ou analista da empresa) (`93`). **Visão:** RH +
  eSocial + folha no mesmo sistema (`94`); agora só **preparar os dados** do S-2200 e da empresa, sem transmitir (`96`).
- **Protótipo clicável** (privado do fundador): https://claude.ai/artifact/Es9RrMmRxccdDEwqNFFUJ9 — 1 painel com as
  estações, 2 conferência em tela de foco, 3 admissão da Carla em etapas numeradas, 4 tela do admitido com a marca da
  empresa. Pelo `97`, a conferência da tela 2 entra filtrada dentro do caminho da pessoa.
- Feito em código: rascunho da ficha saiu do localStorage (sessionStorage, nada da seção sensível, apagado ao sair) e
  a página RH parou de mostrar "Admissão em breve" (`6cee983`).

**Ao retomar:** perguntar ao fundador se o protótipo precisa de mais uma volta (caminho único da tela 3 levando à
conferência só da pessoa e voltando ao painel) e então planejar a implementação em passos, nesta ordem sugerida:
(1) esqueleto de tipos de página (painel, caminho da pessoa, tela de foco, assistente, configuração — `DEC-RH-74` em
revisão); (2) caminho da pessoa + conferência com devolução em lote; (3) rascunho no servidor; (4) mapa S-2200 e campos
que faltam; (5) e-mail pela conta da empresa; (6) modelos por blocos; (7) assinatura própria. Cada um com rodada curta
antes. Pendências do fundador: aprovar ou não o e-CNPJ da Arktall (`98`); P-5 (conversas com software houses).


**2026-12-03 — fundação de engenharia (`DEC-RH-78`…`84`, commits `520fd47`…, ainda não enviados ao GitHub):** backend
movido para `apps/api` (com `./mvnw`); CI no GitHub Actions (`git push` roda; `git push work` salva no ramo `wip` sem CI,
configurado por `scripts/setup-git.sh`); **Spring Security negando por padrão** (`shared/authorization/SecurityConfig`,
`PublicRoutes` + `PublicRoutesTest` que cruza as rotas reais); `/actuator/health`; README; banco de desenvolvimento em
container Podman (porta 5433, `scripts/dev-api.sh` sobe banco + backend com o perfil `demo`); telas com **login real**,
sessão que se renova e a chave **Configurações → Aparência → Dados** (simulados × backend real, só em dev); React Hook
Form + Zod começando pelo login; **login com Google e Microsoft** pronto no backend e nas telas, esperando o fundador criar
as credenciais (passo a passo no `DEC-RH-81`). Backend: 150 testes verdes.

**Atrito já conhecido para ligar as telas no backend real (próximo trabalho natural):**
- O seed `demo` do backend cria só o administrador da plataforma (`painel@arktall.demo` / `demo-arktall-123`) e uma
  empresa sem ninguém: no modo real só o Painel aparece. Precisa de um seed parecido com o do mock (Marina, departamentos,
  Carla em revisão, Daniel convidado).
- O mock tem `GET /api/companies/{id}/department-managers`, que **não existe** no backend; `GET /api/companies` no backend
  é a busca do administrador da plataforma (exige `q`), não a lista do mock.
- As telas de 01/12 (`DEC-RH-74`) foram feitas sobre o mock: conferir campo a campo o que o backend devolve.
- Próximo passo técnico sugerido: contrato de API (OpenAPI gerado pelo backend → tipos do front gerados), para mock e
  backend não divergirem de novo.


**2026-12-01:** telas da admissão reorganizadas (`DEC-RH-74`, incluindo a Ficha mascarada), logo novo e **temas de
aparência** (`DEC-RH-76`: Escuro, Petróleo, Terracota, Grafite em Configurações → Aparência), dropdowns com seletor
próprio (Radix Select) e o **padrão global de seleção** (`DEC-RH-77`: pílula, 13 px, `components/ui/selection.ts`),
enviados ao GitHub. **Pendente do fundador:** escolher o tema padrão comparando os quatro e decidir se os outros ficam. Ao
retomar, cumprimente e pergunte ao fundador por onde seguir:

1. **"revisão"** — o fundador pediu a **revisão da fase Admissão commit a commit** (`git log --oneline f58b9cc^..c2fa70b`):
   o que cada commit faz, uma mini aula de Java + Spring Boot do que as funções fazem e o que ele pode aprender. Não
   precisa ser super didático. Quando ele disser "revisão", comece por aqui.
2. **Plano do RH/DP (2026-12-03):** pesquisa feita e plano completo em `docs/PLANO-RH-DP.md` (`DEC-RH-75`, `PROPOSTA`):
   o RH faz tudo o que um RH/DP faz, o contador calcula, transmite e devolve comprovantes; catálogo por processo
   (admissão, prazos de contrato, cadastro vivo, férias, ausências, benefícios, fechamento, desligamento, SST,
   autoatendimento, ponto, RH estratégico) e **ondas 0–9**. Próximo: rodada **P-10** (fronteira, ordem das ondas × Acessos
   v1, peças "prazo legal" e "tarefa com devolução"). A onda 1 absorve o que estava aqui (checklist de conferência, RH em
   nome do admitido, admissão presencial).
3. Pendências de tela anotadas: "O que vai fazer" e "Benefícios" na proposta (campos novos na admissão); admitido vê
   "Departamento a definir" (a visão dele precisa trazer o nome do departamento e do gestor); "SOFTWARE" no logo × a
   `DEC-RH-72` (perguntado ao fundador se registra que o logo mantém o "Software" como desenho).
4. As opções anteriores continuam: portão do dado real, Acessos v1, mural. (Login nas telas: feito em 2026-12-03.)
5. **Aula** pedida pelo fundador sobre os tópicos de estudo (Spring Security, CI, contrato de API, operação, LGPD
   para dado sensível, conversa de descoberta com cliente) — primeiro conversar, depois a aula.

## 7. Ambiente

- Node.js 22 e npm; JDK 21 em `~/.local/opt`; podman para os testes. O backend mora em `apps/api` (`DEC-RH-78`) e
  traz o Maven Wrapper (`./mvnw`, Maven 3.9.9 baixado sozinho). **No Fedora o `java` padrão é o 25**
  (quebra o Mockito do Boot 3.3): `export JAVA_HOME=~/.local/opt/jdk-21.0.13.1+2; export PATH=$JAVA_HOME/bin:$PATH`,
  depois `systemctl --user start podman.socket` e `cd apps/api && ./mvnw verify`. Detalhes no `README.md`.
- E2E: `cd apps/ui && npm run e2e` (sobe o Vite sozinho; Chromium já instalado em `~/.cache/ms-playwright`).
  Arquivos enviados no backend local ficam em `apps/api/data/files` (fora do git; `FILES_ROOT` em produção).
- Telas: na raiz, `npm install` e `npm run dev` (http://localhost:5173, dados simulados); `npm test`, `npm run lint`,
  `npm run build`. No Windows, parar o `npm run dev` pode deixar o `node` do Vite órfão segurando a porta 5173: encerrar
  o processo pelo PID antes de subir de novo.
- Falta para o Tauri (Fase 1, passo 5): Rust (`rustup`) e `webkit2gtk4.1-devel libappindicator-gtk3-devel librsvg2-devel`
  (o fundador roda com `! sudo dnf install ...`).
- Banco local de desenvolvimento, se for criado: nome `arktall`.
- **Claude Code dentro do VS Code em Flatpak:** `podman`, `node` e `npm` não existem no sandbox; rodar no sistema com
  `flatpak-spawn --host --directory=<pasta> <comando>` (ex.: `flatpak-spawn --host --directory=$HOME/Arktall npm test`).
