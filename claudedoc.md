# claudedoc.md — Passagem de contexto do Arktall One (atualizado em 2026-11-30, à tarde)

> **Único documento de status do projeto, com dois usos:**
> 1. **Próxima sessão de trabalho:** leia `CLAUDE.md` inteiro e depois este arquivo. **Ponto exato de retomada: seção 6.**
> 2. **Colocar outra IA no contexto:** copie a partir da linha `---` abaixo e cole como primeira mensagem.
>
> Em conflito, valem `CLAUDE.md` e `docs/DECISOES-TECNICAS.md`. **Atualize este arquivo ao fim de todo passo.**
> (Até 2026-11-29 havia também um `docs/PROMPT-CONTEXTO-IA.md`; ele foi fundido aqui para não termos dois resumos.)

---

Você vai trabalhar no **Arktall One**, produto da **Arktall**, empresa do fundador, que desenvolve sozinho. O repositório
é `AbnerLevino/Arktall-RH` (privado), na pasta local `~/Arktall-RH` no Fedora (máquina principal) e
`C:\Users\abner.levino\dev\Arktall` no Windows (`DEC-RH-62`). O nome do repositório fica até a P-3.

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
  e `mvn verify`. **Envio ao GitHub só com o ok do fundador.**
- Peça confirmação antes de alterar migrations, `shared/authorization/`, `identity/session/`, `identity/authentication/`,
  `pom.xml`, `application*.yml`, as seções de decisões do `CLAUDE.md`, e qualquer coisa com segredos ou custo.
- Ao fim de cada passo: atualize o status no `CLAUDE.md`, este arquivo e as decisões tomadas.
- Se o fundador disser **"leitura"**, ele quer a explicação didática das etapas, não só a tabela. Proteja o foco: a visão
  grande orienta a arquitetura, a entrega é o recorte da fase atual.

## 2. O que é o sistema

O Arktall One é **um sistema único para a empresa inteira**. Um **núcleo** comum (organização, pessoas, identidade,
permissões, eventos, conversas) e **módulos** por cima: RH (primeiro), Acessos, TI, Chamados internos, Desk e, no futuro,
Projetos, Lousa, área de trabalho completa e BI. A tese: **a empresa usa só o Arktall One**, com tudo integrado de verdade.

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

**Achados da análise do código que mudaram o plano** (vale lembrar antes de mexer):
- **`AFTER_COMMIT` × RLS:** o `CompanyRlsFilter` aplica `app.current_company_id` só dentro da transação da requisição. Um
  listener `AFTER_COMMIT` rodaria sem esse contexto e falharia fechado. Daí a proposta de outbox (`DEC-RH-56`).
- **`SECURITY DEFINER` × `FORCE`:** o app (`arktall_app`) é dono das tabelas, sem `BYPASSRLS`, e o `FORCE` aplica o RLS ao
  dono. Uma `SECURITY DEFINER` simples voltaria vazia. Vale também para a `company_has_feature` do `DEC-RH-17`.
- **Papéis:** os papéis atuais cobrem o Acessos v1 **menos** cadastrar sistemas, montar pacotes e conectar o GitHub App, e
  `MembershipRole` tem um valor só por vínculo. Daí a proposta de "administrador do módulo" (`DEC-RH-58`).

## 5. Decisões importantes e pendências

- **Contratos (`DEC-RH-53`):** o tipo (CLT, experiência/prazo determinado, aprendiz, estágio, temporário, PJ), a vigência,
  a data de fim e o **motivo de término** moram no **`employment_contract`** com vigência, não no vínculo. Um `CHECK` no
  contrato amarra motivo × tipo. **O que a lei fixa o sistema impõe; a política da empresa ela configura.** A matriz é
  **provisória** até a validação com contador.
- **P-1 (`DEC-RH-54`):** para listar os vínculos da própria pessoa, uma **função do banco** liga `app.current_person_id`,
  lê e desliga, com uma policy nova em `membership`. Nenhum código Java mexe nessa configuração (teste de salvaguarda).
- **Propostas ainda não confirmadas:** `DEC-RH-56` (eventos por tabela de outbox desde o início), `DEC-RH-57` (nunca
  chamar API externa dentro de transação), `DEC-RH-58` (pacote de acessos = função + nível + projeto; administrador do
  módulo como concessão separada).

**Pendências do fundador:**
- **P-3:** nome final, "Arktall One" ou "Arktall"; depois, renomear o repositório e a pasta.
- **P-5:** conversar com 3–4 software houses.
- **P-6:** validar a matriz de contratos com contador.
- **P-7:** confirmar `DEC-RH-56`/`57`.
- **P-8:** rodada da Fase 2 sobre o `DEC-RH-58`.
- **P-9 (média):** rodada do **modelo de dados de plataforma**: um banco só, núcleo completo, peças compartilhadas, mapa
  por módulo e regras de integração (detalhe no `CLAUDE.md`, seção 7). Vem antes de 0.5 e 0.8.
- **Exportar (`DEC-RH-63`/`64`):** hoje exporta Pessoas e Departamentos em Excel pela pílula da casca; a evolução
  planejada (pacotes para o contador, dados para análise/Power BI, auditoria de acessos, dados do titular pela LGPD,
  agenda `.ics`, exportação completa ao sair, API/webhooks) está guardada no `DEC-RH-64` para implementar depois.
- Também em aberto: **contraste dos botões** (branco sobre o primary dá 3,6:1, `DEC-RH-61`) e **atualizar o Spring Boot
  3.3.4**, cuja linha saiu do suporte gratuito (mexe no `pom.xml`).

## 6. Próximo passo (ponto exato de retomada)

Ao retomar, cumprimente, resuma em poucas linhas onde paramos e o que falta, e siga **explicando antes o quê e o porquê**:

0. **Primeiro, perguntar ao fundador** qual caminho segue: (a) telas pelos **fluxos** (entrar, ativação por código,
   Primeiros passos, criar departamento), que também servem de material clicável para as conversas da P-5; ou (b) a
   **rodada da P-9** (modelo de dados de plataforma), que deve vir antes de 0.5 e 0.8. Telas: manter Pessoas e
   Departamentos simples até a P-9 sair; novo endpoint só entra no mock marcado `PROPOSTA`.

Depois, no backend:

1. **0.6:** `@Transactional` no `MembershipService.changeRole` (duas gravações: o vínculo e o encerramento das gerências)
   e teste. É o menor; bom para aquecer.
2. **0.5:** P-1. Policy em `V6__create_membership_table.sql` + função do banco que liga `app.current_person_id`, lê e
   desliga; consulta no `MembershipRepository`; testes contra Postgres real (A não vê B; fora da função nada é liberado) e
   teste de salvaguarda. **Migration é arquivo crítico: mostrar o SQL ao fundador antes.**
3. **Rodada curta do 0.8:** perguntas da seção 7 de `docs/CONTRATOS-E-PROCESSOS-DP.md`.
4. **0.8:** `employment_contract` com vigência, tipo, fim e motivo de término com `CHECK`.
5. Depois: **Fase 1**, a partir do passo 1b (`GET /api/me`, usando a função do 0.5). Em seguida, **Fase 2, Acessos v1
   manual**: eventos, catálogo, pacotes, tarefas, desligamento com comprovante e expiração por contrato.

## 7. Ambiente

- Node.js 22 e npm; JDK 21 e Maven em `~/.local/opt`; podman para os testes.
- Telas: na raiz, `npm install` e `npm run dev` (http://localhost:5173, dados simulados); `npm test`, `npm run lint`,
  `npm run build`. No Windows, parar o `npm run dev` pode deixar o `node` do Vite órfão segurando a porta 5173: encerrar
  o processo pelo PID antes de subir de novo.
- Falta para o Tauri (Fase 1, passo 5): Rust (`rustup`) e `webkit2gtk4.1-devel libappindicator-gtk3-devel librsvg2-devel`
  (o fundador roda com `! sudo dnf install ...`).
- Banco local de desenvolvimento, se for criado: nome `arktall`.
