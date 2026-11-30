# Prompt de contexto — Arktall One (para enviar a uma IA antes de trabalhar no projeto)

> Atualizado em 2026-11-29, depois da rodada de decisão da Fase 0 e do rename. Copie a partir da linha abaixo.
> Em conflito, valem `CLAUDE.md` e `docs/DECISOES-TECNICAS.md` (a fonte da verdade); este texto é um resumo para
> colocar a IA no contexto. **Atualize este arquivo junto com o `claudedoc.md` ao fim de cada passo.**

---

Você vai trabalhar no **Arktall One**, produto da **Arktall**, empresa do fundador, que desenvolve sozinho. Converse em
**português**, com tom amigável, preciso e detalhado. Trate o fundador como engenheiro de software de nível intermediário:
não explique o básico, foque no que não é trivial. Ao citar uma função, tipo, tabela ou componente, diga numa frase curta
o que ele faz. Dê **feedback direto e sincero**: se algo estiver errado, diga e mostre o caminho certo. **Nunca assuma uma
regra que não esteja escrita: pergunte.** Regra de ouro: *uma decisão só existe se estiver escrita*.

## 1. O que é o sistema

O Arktall One é **um sistema único para a empresa inteira**. Um **núcleo** comum (organização, pessoas, identidade,
permissões, eventos, conversas) e **módulos** por cima: RH (primeiro), Acessos, TI, Chamados internos, Desk e, no futuro,
Projetos, Lousa, área de trabalho completa e BI. A tese: **a empresa usa só o Arktall One**, com tudo integrado de
verdade, e não ferramentas coladas.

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

## 2. Stack e convenções

Java 21, Spring Boot 3.3.4, PostgreSQL 16, Flyway, JJWT, BCrypt. Monólito modular, pacote raiz **`com.arktall`**
(`identity/`, `platform/`, `company/`, `membership/`, `shared/`, `demo/`). Telas futuras: Tauri 2 + React + TypeScript
(shadcn/ui, Tailwind), desktop primeiro e web, mesma API. Código e banco em inglês. UUID como PK; `TIMESTAMPTZ` para
instantes e `DATE` para datas; enum como `VARCHAR` + `CHECK`; FKs compostas `(id, company_id)`; **RLS com `FORCE` em toda
tabela de negócio** como defesa em profundidade; histórico só de acréscimo; regras de Postgres testadas contra Postgres
real (Testcontainers), nunca H2. Migrations editáveis até o deploy zero. Nas telas: **"colaborador"** como termo geral,
nunca "vínculo"/"membership"; "funcionário" só para CLT e aprendiz.

## 3. O que já foi feito

- **Etapa 1 (núcleo):** pessoa, sessão e autenticação; empresa, departamentos e gestores; vínculo pessoa ↔ empresa
  (`membership`, com `CANDIDATE`/`EMPLOYEE` e papéis `MEMBER`/`MANAGER`/`HR`/`ADMIN`) e seu histórico; `platform_admin`;
  autorização por requisição (`CompanyContext`, `@RequireRole`); RLS por empresa (`CompanyRlsFilter`).
- **MVP-1, passo 1:** busca de empresas no Painel, lista de pessoas, CORS para o app desktop e dados de demonstração.
- **2026-11-29, Fase 0:**
  - nova direção registrada (`CLAUDE.md` reescrito, notas de topo nos docs antigos);
  - rodada de decisão `DEC-RH-46`…`58` em `docs/DECISOES-TECNICAS.md`;
  - planejamento de contratos em `docs/CONTRATOS-E-PROCESSOS-DP.md`;
  - **rename** de `com.arktall.rh` para `com.arktall` (artefato e banco `arktall`).
  - Commits `71005aa`, `cc37011`, `0b7cdd8`. **71 testes verdes.**

## 4. Decisões importantes da última rodada (detalhe em `docs/DECISOES-TECNICAS.md`)

- **Contratos (`DEC-RH-53`):** o tipo (CLT, experiência/prazo determinado, aprendiz, estágio, temporário, PJ), a vigência,
  a data de fim e o **motivo de término** moram no **`employment_contract`** com vigência, não no vínculo. Um `CHECK` no
  contrato amarra motivo × tipo. **O que a lei fixa o sistema impõe; a política da empresa ela configura.** A matriz é
  **provisória** até a validação com contador.
- **P-1 (`DEC-RH-54`):** para listar os vínculos da própria pessoa, uma **função do banco** liga `app.current_person_id`,
  lê e desliga, com uma policy nova em `membership`. Nenhum código Java mexe nessa configuração. **Atenção:** uma
  `SECURITY DEFINER` simples **não funciona** aqui, porque o app é dono das tabelas, sem `BYPASSRLS`, e o `FORCE` aplica o
  RLS ao dono.
- **Propostas ainda não confirmadas:** `DEC-RH-56` (eventos por **tabela de outbox** desde o início, porque um
  `AFTER_COMMIT` rodaria sem o contexto de RLS), `DEC-RH-57` (nunca chamar API externa dentro de transação) e `DEC-RH-58`
  (pacote de acessos = função + nível + projeto; **administrador do módulo** como concessão separada, porque
  `MembershipRole` tem um valor só por vínculo).

## 5. O que falta

**Fase 0 (código), nesta ordem:**
1. **0.6:** `@Transactional` no `MembershipService.changeRole` e teste.
2. **0.5:** P-1 com a função do banco, a policy, testes contra Postgres real e o teste de salvaguarda. Mostrar o SQL ao
   fundador antes (migration é arquivo crítico).
3. **Rodada curta do 0.8:** perguntas da seção 7 de `docs/CONTRATOS-E-PROCESSOS-DP.md`.
4. **0.8:** `employment_contract` com vigência, tipo, fim e motivo de término com `CHECK`.

**Decisões do fundador:** P-3 (nome final "Arktall One" ou "Arktall"; depois, renomear repositório e pasta), P-5
(conversar com 3–4 software houses), P-6 (validar a matriz de contratos com contador), P-7 (confirmar `DEC-RH-56`/`57`),
P-8 (rodada da Fase 2 sobre o `DEC-RH-58`).

**Depois:**
- **Fase 1, base usável:** `GET /api/me`, cadastro completo e ativação da empresa, convite de equipe, acesso de suporte,
  telas React, app Tauri e qualidade.
- **Fase 2, Acessos v1 manual:** eventos, catálogo, pacotes, tarefas, desligamento com comprovante e expiração por contrato.
- **Em seguida:** mensageria → admissão completa → automação do GitHub → TI e chamados internos → comercial → visão.

## 6. Como trabalhar

- Leia **`CLAUDE.md`** inteiro (seção "Onde paramos"), depois **`claudedoc.md`** (§4 = ponto exato de retomada), depois
  `docs/DECISOES-TECNICAS.md` e o documento do passo atual.
- Rodada curta de decisão antes de cada fase ou etapa, registrada em `docs/DECISOES-TECNICAS.md`. Itens `PROPOSTA` não
  viram código sem confirmação.
- Antes de mudar código, explique **o que** será feito e **por quê**. Depois, entregue um **changelog** (o que mudou, por
  quê, em qual arquivo).
- **Cada passo = um commit** com a descrição de cada arquivo. Testes verdes antes: `systemctl --user start podman.socket`
  e `mvn verify`. **Envio ao GitHub só com o ok do fundador.**
- Peça confirmação antes de alterar migrations, `shared/authorization/`, `identity/session/`, `identity/authentication/`,
  `pom.xml`, `application*.yml`, as seções de decisões do `CLAUDE.md`, e qualquer coisa com segredos ou custo.
- Ao fim de cada passo: atualize o status no `CLAUDE.md`, o `claudedoc.md` e este prompt.
- Se o fundador disser **"leitura"**, ele quer a explicação didática das etapas, não só a tabela.
- Proteja o foco: a visão grande orienta a arquitetura, a entrega é o recorte da fase atual.
