# Arktall RH — Contexto do projeto para assistentes de IA

> Arktall RH é um produto da **Arktall Software**, empresa do próprio fundador. Não tem relação com nenhum
> empregador do fundador nem com outros projetos pessoais dele — não cite esse contexto aqui.
> Este arquivo é o ponto de entrada para qualquer assistente de IA (ou pessoa) trabalhando neste repositório.

## 0. Como começar

0. **Se existir `claudedoc.md` na raiz do repositório, leia-o logo depois deste arquivo.** É a passagem de
   contexto da última sessão de trabalho (análises, respostas do fundador, pendências, plano e ponto exato de
   retomada). Ele diz o que perguntar primeiro e qual passo vem a seguir. Dossiês de etapas adiadas ficam em
   `docs/` (ex.: `docs/ETAPA-2-PLANOS-E-ASSINATURAS.md`).
   **O plano de ação do MVP (o que fazer, como, por quê, onde paramos) está na seção 7 deste arquivo.**
1. Leia `docs/modelo-de-dados-v2.md` — o modelo de dados original (entidades, decisões `DM-xx`, regras `RI-xx`/
   `RA-xx`, pendências `DA-xx`).
2. Leia `docs/DECISOES-TECNICAS.md` — toda decisão fechada depois do v2. **Em caso de conflito, este arquivo
   vale mais que o v2** — ele existe justamente para corrigir e estender o que o v2 deixou em aberto.
3. Leia este arquivo até o fim antes de tocar em código.
4. Antes de criar uma tabela, regra ou endpoint novo: confira se já existe decisão registrada num dos dois
   documentos acima. Se não existir, **pare e pergunte ao fundador** — não assuma.

## 1. Por que este arquivo existe

A primeira rodada de decisões do projeto foi tomada num chat, numa máquina que o fundador não tem mais acesso —
quase se perdeu. A regra de ouro deste projeto, a partir de 2026-11-19, é: **uma decisão só existe se estiver
escrita**. Nunca em chat sem registro, nunca só na cabeça de quem codou.

- Toda decisão de arquitetura ou regra de negócio nova — mesmo pequena — é registrada em
  `docs/DECISOES-TECNICAS.md` no momento em que é tomada, com o código correspondente (`DM`/`RI`/`RA`/`DA` do
  v2, ou um novo código ali descrito) e o porquê.
- Nenhuma regra marcada "Proposta" no v2 vira "adotada" sem esse registro explícito.
- Ao final de cada etapa (seção 6), as decisões tomadas durante ela entram no doc antes de seguir pra próxima.

## 2. Visão do produto

Arktall RH — plataforma SaaS de RH com a ambição de unificar os sistemas de RH da empresa cliente: núcleo de
identidade e empresa, recrutamento, admissão como ponte (seção 8 do modelo v2), mensageria contextual e, depois,
entitlement por plano de assinatura versionado (`DEC-RH-02`…`DEC-RH-23`, adiado por `DEC-RH-24`).
**Foco atual: MVP usável** (`DEC-RH-25`) — recrutamento + admissão + mensageria simples, em app desktop
(`DEC-RH-26`). Admissão no MVP é para demonstração; dado real só depois de `DA-07`/`DA-08` e orientação jurídica.
Cobrança e gateway de pagamento ficam fora do sistema por decisão de produto; toda operação comercial é manual,
feita por `platform_admin`.

## 3. Stack e convenções

- Java 21, Spring Boot 3.3.4, PostgreSQL 16, Flyway, Spring Security Crypto (BCrypt) para senha, JJWT para
  access token.
- Interface: **Tauri 2 + React + TypeScript** (shadcn/ui + Tailwind) — app desktop para a empresa, web para o
  candidato (e para empresa com PC fraco), mesmas telas, mesma API (`DEC-RH-26`…`28`). Regras para funcionar em
  Fedora e Windows e trocar por Electron sem retrabalho: `docs/MVP-1-DESENHO-TECNICO.md` (seções 2–4).
- Monólito modular (`DM-01`), sem microsserviços.
- Código, nomes de tabela e de coluna em inglês — convenção já em uso em todo o código existente, nunca
  formalizada como decisão separada; se quiser travar isso formalmente, registrar em
  `docs/DECISOES-TECNICAS.md`.
- UUID como chave primária (`DM-08`); `TIMESTAMPTZ` para instantes, `DATE` para datas civis (`DM-09`); enum
  como `VARCHAR` + `CHECK` (`DM-07`).
- FKs compostas `(id, company_id)` entre tabelas de negócio (`DM-05`) — toda tabela nova de negócio carrega
  `company_id` e segue esse padrão.

## 4. Organização dos módulos (pacotes)

```
com.arktall.rh
  identity/      pessoa, sessão/refresh token, autenticação (existe)
  platform/      platform_admin — administração das empresas clientes (Etapa 1)
  company/       company, department, department_manager (Etapa 1)
  membership/    membership, membership_assignment (Etapa 1)
  shared/        exceções, CompanyContext / autorização por recurso, CORS
  demo/          dados de demonstração (só com o perfil Spring `demo`; nunca em produção)

apps/            (MVP-1, ainda não criado)
  ui/            todas as telas (React); nunca importa Tauri — usa a interface Platform
  desktop/       moldura Tauri 2
  web/           mesma ui/ publicada como site
```

Regras: controller sem lógica de negócio nem acesso direto a repository; um módulo não acessa o interior de
outro módulo; sem dependência circular.

## 5. Mecanismos centrais já decididos

- **Sessão sem empresa**: o access token carrega só `personId`. Não existe passo de "selecionar empresa" no
  login. Toda ação que acontece "dentro" de uma empresa leva `companyId` na própria URL do recurso, e é
  autorizada por requisição (`CompanyContext`, ver `docs/DECISOES-TECNICAS.md`) — nunca por um contexto
  guardado em sessão.
- **RLS como defesa em profundidade**: Row Level Security no Postgres isola dado de uma empresa do de outra,
  como camada extra atrás do filtro explícito por `company_id` que o código já faz. RLS nunca decide quem pode
  fazer o quê dentro da mesma empresa — isso é sempre regra de aplicação (`RA-xx`).
- **Três checagens independentes por requisição** (`DEC-RH-09`): (1) empresa existe e `company.status = ACTIVE`;
  (2) vínculo e papel do usuário (`@RequireRole`); (3) direito da empresa à funcionalidade (`@RequireFeature`,
  `FeatureAccessService` — Etapa 2, adiada: no MVP a terceira checagem não existe e toda empresa `ACTIVE` usa tudo). Acesso a uma feature = features de base ∪ plano vigente ∪ concessões válidas.
- **Estado comercial é derivado, nunca guardado na empresa** (`DEC-RH-03`): `company.status` é só operacional
  (`ACTIVE`/`SUSPENDED`/`CLOSED`); "tem assinatura vigente?" se responde pelas vigências de `subscription`.
- **Histórico só de acréscimo**: vigência fecha, nunca é reescrita; composição de plano publicada é imutável
  (`plan_version`); concessões e status guardam autor e motivo.
- **Testes de regra específica do Postgres** (índice parcial, `EXCLUDE USING gist`, índice funcional) precisam
  rodar contra um Postgres real via Testcontainers — H2 não reproduz esse comportamento fielmente.

## 6. Plano de etapas

Reordenado em 2026-11-21 (`DEC-RH-24`/`25`/`26`): foco num MVP usável. As etapas do MVP levam o prefixo `MVP-`;
os números antigos ficam entre parênteses porque decisões já registradas os citam.

| Etapa | Conteúdo | Status |
| --- | --- | --- |
| 0 | Ambiente (Maven/Docker) + correção da RI-05 | RI-05 corrigida; testes rodam local (podman); CI/deploy pendente |
| 1 | `company`, `platform_admin`, `department`, `membership`, `membership_assignment`, `department_manager`, `CompanyContext`, RLS | Concluída (`2191f6c`, `4502fc0`; ajustes do Passo 1 da Etapa 2 em `7afdf1e`) |
| MVP-1 | App desktop (Tauri) + Painel Arktall + ativação por código + convite de equipe + Primeiros passos + telas da base (`DEC-RH-27`…`35`) | **Em andamento** — desenho técnico em `docs/MVP-1-DESENHO-TECNICO.md`; rodada feita em 2026-11-22 (`DEC-RH-36`…`42`) |
| MVP-2 | Mensageria simples (antiga Etapa 3) — antes do recrutamento, porque `application` cria conversa contextual na mesma transação | Não iniciada |
| MVP-3 | Recrutamento (`job_opening`, `application`) (antiga Etapa 4) | Não iniciada |
| MVP-4 | Admissão (seção 8 do v2) (antiga Etapa 5) — para demonstração; dado real só depois de `DA-07`/`DA-08` e orientação jurídica | Não iniciada |
| Contador | Portal do contador: o escritório contábil como ator próprio, vendo as empresas clientes (`DEC-RH-42`, pesquisa em `docs/PESQUISA-FUTURO-CONTABIL.md`) | Logo depois do MVP pronto, **antes da Etapa 2** (`DEC-RH-44`) |
| 2 | Planos, assinaturas e controle de acesso por funcionalidade (`DEC-RH-02`…`23`) | **Adiada** (`DEC-RH-24`). Passos 0–1 feitos; dossiê em `docs/ETAPA-2-PLANOS-E-ASSINATURAS.md` |
| Web | Versão web do mesmo app (mesmas telas) | Depois do MVP |

Cada etapa passa por uma rodada curta de decisão **antes** de ser codada (igual foi feito para a Etapa 1),
registrada em `docs/DECISOES-TECNICAS.md` — não se tenta fechar o detalhe de todas as etapas futuras de uma vez
só, por escolha explícita do fundador (2026-11-19).

## 7. Plano de ação do MVP — o que fazer, como e por quê

> Escrito em 2026-11-22, a pedido do fundador, para que nada seja feito no escuro. **Atualize a linha "Onde
> paramos" e o status de cada passo ao final de todo passo**, junto com o `claudedoc.md`.

### 7.1 Onde paramos

- **Etapa atual:** MVP-1, **passo 1 concluído** (falta só o `GET /api/me`, que espera a decisão **P-1** abaixo).
- **Próximo passo:** decidir P-1 → passo 1b (`GET /api/me`) → passo 2.
- **Decisões em aberto:**
  - **P-1 — RLS × `GET /api/me`.** A tela inicial precisa saber em quais empresas a pessoa trabalha, mas o RLS da
    tabela `membership` só deixa ver uma empresa por vez. Recomendação: uma segunda regra de RLS, "cada pessoa vê
    os próprios vínculos". Alternativa: uma função do banco só para isso (padrão do `DEC-RH-17`).
- **Testes:** `systemctl --user start podman.socket` e depois `mvn verify` (71 testes verdes em 2026-11-22).

### 7.2 Regras de trabalho (valem para todos os passos)

1. **Antes de cada etapa, uma rodada curta de decisão** com o fundador, registrada em `docs/DECISOES-TECNICAS.md`.
   Pergunta nova que aparecer no meio do passo: para, pergunta e registra. Nunca assumir.
2. **Cada passo = um commit**, com mensagem que descreve a alteração de cada arquivo. Testes verdes antes de
   commitar. Envio ao GitHub (`AbnerLevino/Arktall-RH`, privado) só com o ok do fundador.
3. **MVP enxuto, mas completo e caprichado** (`DEC-RH-36`): o que entra, entra inteiro (regras, validações, visual).
4. **Fim de passo:** atualizar 7.1, o status na tabela 7.3 e o `claudedoc.md`.

### 7.3 Sequência

**Por que esta ordem:** primeiro a base onde tudo se apoia (empresa, conta, equipe), depois as conversas (porque
a candidatura já nasce com uma conversa), depois o recrutamento, depois a admissão (que recebe quem foi
contratado). O Portal do contador vem depois do MVP porque precisa da admissão funcionando. Planos e assinaturas
só fazem sentido com o sistema quase completo e indo para o ar (`DEC-RH-44`).

#### MVP-1 — Base + app desktop (`DEC-RH-27`…`45`; como fazer: `docs/MVP-1-DESENHO-TECNICO.md`)

**Pronto quando:** a Arktall cadastra a empresa e gera o código → o cliente ativa e vira `ADMIN` → segue os
Primeiros passos → convida o RH → o RH entra e monta departamentos e equipe. Tudo no app desktop (Fedora e
Windows) e na web.

| Passo | O quê | Como | Por quê | Status |
|---|---|---|---|---|
| 1 | Leituras para as telas + CORS + dados de demonstração | `GET /api/companies?q=` (busca do Painel por nome/CNPJ, `DEC-RH-43`); `GET /api/companies/{id}/memberships` (lista de pessoas com e-mail); CORS para as origens do Tauri e da web; perfil `demo` | As telas precisam ler antes de escrever; o CORS é o que deixa o app desktop falar com a API | **Feito** (falta só o 1b) |
| 1b | `GET /api/me` | Quem sou, se sou `platform_admin`, minhas empresas e papel em cada | Decide para onde a pessoa vai depois do login | Espera **P-1** |
| 2 | Cadastro completo da empresa + ativação | V3 com todos os campos (`DEC-RH-41`); CNPJ normalizado, alfanumérico, com raiz (`DEC-RH-45`); `company.activated_at`; `PUT /api/companies/{id}`; tabela `company_activation_code`; resgate = raiz do CNPJ + código de 5 caracteres, 7 dias, limite de tentativas (`DEC-RH-37`) | Sem empresa ativada, ninguém entra no sistema | A fazer |
| 3 | Convite de equipe + Primeiros passos | Tabela `company_invite` (código + e-mail do convidado); `ADMIN`/`HR` convidam, só `ADMIN` convida `ADMIN` (`DEC-RH-38`); aceite cria o vínculo ou converte o candidato; progresso dos Primeiros passos calculado do que já existe | É como a equipe entra, já que não mandamos e-mail | A fazer |
| 3b | Acesso de suporte + "lembrar de mim" | Tabela `support_access_grant`: o `ADMIN` concede com prazo e revoga quando quiser, e cada ação da Arktall fica registrada (`DEC-RH-40`); sessão com `rememberMe`: 30 dias ou 12 h (`DEC-RH-39`) | A Arktall só mexe na equipe com a permissão do cliente | A fazer |
| 4 | Base das telas | `apps/` com npm workspaces; `apps/ui` em React + TypeScript + Vite + shadcn/ui + Tailwind + fonte Inter; interface `Platform` (versão web); telas de entrar/criar conta com "lembrar de mim" | Todas as telas vivem num lugar só e servem desktop e web | A fazer |
| 5 | App desktop | `apps/desktop` com Tauri 2 e a versão Tauri da `Platform` (cofre do sistema para a sessão). **Antes:** o fundador instala o Rust (`rustup`) e roda `! sudo dnf install webkit2gtk4.1-devel libappindicator-gtk3-devel librsvg2-devel` | Desktop primeiro (`DEC-RH-26`) | A fazer |
| 6 | Telas do MVP-1 | Painel Arktall (busca + "precisa de atenção" + cadastro + gerar código); "Tenho um código"; Primeiros passos; Pessoas (lista, convidar); Departamentos; Empresa (só leitura); acesso de suporte | É o que o cliente vê; segue os princípios de tela do `DEC-RH-35` | A fazer |
| 7 | Qualidade | Playwright em Chromium e WebKit com a história do MVP-1; GitHub Actions gerando o instalador de Windows; roteiro de teste manual no Windows | Garantir que funciona igual no Fedora e no Windows | A fazer |

#### MVP-2 — Mensageria simples

- **Rodada antes:** só a conversa da candidatura (RH ↔ candidato)? Atualização ao abrir a tela ou em tempo real?
  Confirmação de leitura entra?
- **O quê:** conversa ligada a um assunto (a candidatura), mensagens e tela de conversa.
- **Por quê antes do recrutamento:** a candidatura cria a conversa na mesma transação, então a conversa tem que
  existir primeiro.

#### MVP-3 — Recrutamento

- **Rodada antes:** como o candidato vê vagas de todas as empresas sem furar o RLS; quando o histórico profissional
  aparece para outra empresa (`DA-05`); etapas do funil fixas (`NEW`…`REJECTED`).
- **O quê:** vagas (`job_opening`), link público da vaga, candidato se cadastra pela web e se candidata
  (`application`), funil do RH, perfil global básico (`DEC-RH-32`), transparência para o candidato: linha do
  tempo, aviso de fase, reprovação comunicada (`DEC-RH-31`).

#### MVP-4 — Admissão (para demonstração)

- **Rodada antes:** o contador entra já (convite e validação) ou o RH valida sozinho? Onde ficam os arquivos
  (`DA-08`)? Documento gerado por modelo ou só upload? Prazos de retenção (`DA-07`), provisórios.
- **O quê:** o contratado preenche a ficha e envia documentos, o RH (e/ou o contador) valida, e a pessoa vira
  funcionária. Dado real só depois de `DA-07`/`DA-08` e de orientação jurídica.
- **MVP pronto** = a história do vídeo funciona de ponta a ponta (`DEC-RH-34`).

#### Contador — Portal do contador (`DEC-RH-42`, `DEC-RH-44`)

- **Antes:** conversar com 5 a 10 escritórios contábeis reais (`docs/PESQUISA-FUTURO-CONTABIL.md` §5) e fazer a
  rodada de decisão.
- **O quê:** o escritório contábil como ator próprio, numa tela com todas as empresas clientes, pacotes de
  admissão, pendências e prazos.

#### Etapa 2 — Planos e assinaturas · Web

- Etapa 2: retomar o dossiê `docs/ETAPA-2-PLANOS-E-ASSINATURAS.md` (Passos 0–1 já feitos).
- Web: publicar a mesma `apps/ui` como site.

