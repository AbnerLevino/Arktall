# MVP-1 — Desenho técnico: app desktop, Painel Arktall, ativação e telas da base

> Escrito em 2026-11-21, a partir da discussão com o fundador registrada em `docs/DECISOES-TECNICAS.md`
> (`DEC-RH-27`…`DEC-RH-35`). É o **como fazer** do MVP-1; o **porquê** está nas decisões. Itens marcados
> **[rodada]** ainda precisam de resposta do fundador antes de virar código (seção 9).
> **Atualizado em 2026-11-22** com a rodada do MVP-1 (`DEC-RH-36`…`42`): todos os itens [rodada] estão respondidos.

## 1. O que o MVP-1 entrega

Ao final do MVP-1, esta parte da história do vídeo (`DEC-RH-34`) funciona de ponta a ponta, no app desktop
(Fedora e Windows) e na web:

1. A Arktall, no **Painel Arktall**, cadastra a empresa cliente completa e gera um **código de ativação**.
2. O cliente instala o app (ou abre a web), cria a conta dele (ou entra com uma existente), digita o código e vira
   `ADMIN` da empresa.
3. Cai em **Primeiros passos**; convida o RH com um **código de convite**.
4. O RH cria a conta, digita o código, entra na equipe e monta departamentos e funcionários.

Mensagens (MVP-2), vagas e candidaturas (MVP-3) e admissão (MVP-4) ficam para as etapas seguintes.

## 2. Organização do repositório

```
Arktall-RH/
  pom.xml, src/          ← backend Java (já existe; não muda de lugar)
  apps/
    ui/                  ← TODAS as telas (React + TypeScript + Vite). Não sabe onde roda.
      src/platform/      ← a porta "Plataforma" (seção 3) + implementação para navegador
      src/api/           ← cliente HTTP da API (tipos gerados ou escritos à mão)
      src/features/      ← telas por assunto: auth, activation, painel, onboarding, company, people…
    desktop/             ← moldura Tauri 2: config, ícones, implementação Tauri da "Plataforma"
    web/                 ← publicação da mesma ui/ como site (só config de build)
  package.json           ← workspace (npm workspaces) ligando apps/*
```

- Gerenciador: **npm workspaces** (o npm já está instalado; evita mais uma ferramenta).
- `apps/ui` é um pacote; `apps/desktop` e `apps/web` só o empacotam. Nenhuma tela vive fora de `apps/ui`.
- Componentes: **shadcn/ui** (sobre Radix) + **Tailwind CSS**; fonte **Inter** empacotada no app (não usa fonte do
  sistema). Ícones: lucide.
- Rotas de tela: React Router. Estado de servidor: TanStack Query (cache, recarregar, carregando/erro).
  Formulários: React Hook Form + Zod (a mesma validação descreve o formulário e a mensagem de erro).

## 3. A porta "Plataforma" (o que deixa trocar Tauri por Electron sem mexer em tela)

Toda necessidade "do computador" passa por uma única interface TypeScript, `Platform` — as telas só conhecem
ela:

```ts
interface Platform {
  kind: 'web' | 'tauri' | 'electron';
  secureStore: { get(key: string): Promise<string | null>; set(key: string, v: string): Promise<void>;
                 remove(key: string): Promise<void> };      // sessão (refresh token)
  notify(title: string, body: string): Promise<void>;      // notificação do sistema
  openFile(filters?: FileFilter[]): Promise<PickedFile | null>;
  saveFile(name: string, data: Blob): Promise<void>;
  openExternal(url: string): Promise<void>;                // abrir link no navegador
  checkForUpdate(): Promise<UpdateInfo | null>;            // web: sempre null
}
```

Implementações: `apps/ui/src/platform/web.ts` (APIs do navegador), `apps/desktop/src/platform/tauri.ts` (plugins
oficiais do Tauri). Electron no futuro = escrever `electron.ts` com a mesma interface + uma moldura nova em
`apps/electron/`. **Regras:**

1. Nenhum `import '@tauri-apps/...'` fora de `apps/desktop/`. (Regra de lint: `no-restricted-imports`.)
2. Nenhuma regra de negócio em Rust. O lado Rust do Tauri fica só com o código gerado pelo `create-tauri-app` e o
   registro dos plugins.
3. Só plugins oficiais do Tauri (`store`/`stronghold`, `notification`, `dialog`, `fs`, `opener`, `updater`).
4. O app fala com o backend **só por HTTP** (a mesma API da web) — nunca pela ponte interna do Tauri.

## 4. Riscos Windows × Fedora e como cada um é tratado (`DEC-RH-27`)

| Risco | Tratamento |
|---|---|
| Motores diferentes: WebKitGTK no Fedora, WebView2 (Chromium) no Windows | Build mirando o motor mais exigente (Safari/WebKit 16 no `build.target` do Vite + Browserslist); componentes Radix/shadcn, testados em Safari |
| Fonte do sistema muda o layout | Fonte Inter empacotada, tamanhos em `rem`, sem depender de fonte instalada |
| Diferença só aparece no Windows | Testes de tela com **Playwright em Chromium e WebKit** rodando no Fedora a cada mudança; CI com Windows |
| Gerar instalador de Windows a partir do Linux é frágil | **GitHub Actions** com `windows-latest` gera o `.msi`/`.exe`; `ubuntu-latest` gera `.AppImage`/`.rpm`; cada versão roda os testes nos dois |
| Windows 10 antigo sem WebView2 | Instalador com o instalador do WebView2 embutido (`webviewInstallMode: embedBootstrapper`) |
| **Origem diferente por sistema** (Tauri 2: `http://tauri.localhost` no Windows, `tauri://localhost` no Linux/macOS) | CORS do backend libera as duas, mais a origem da web; teste de integração do CORS |
| Aviso "o Windows protegeu o computador" (app sem assinatura) | Aceito para os vídeos e testes; certificado de assinatura entra antes do primeiro cliente real (custo pago) |
| Caminhos de arquivo e quebra de linha (`\` × `/`, CRLF) | Só APIs de arquivo do Tauri; `.gitattributes` com `eol=lf` |
| Teste manual | Antes de cada entrega, roteiro curto numa máquina Windows (VM ou PC emprestado) |

## 5. Backend: o que entra (proposta; vira migration depois da rodada)

### 5.1 Tabelas novas

**`company_activation_code`** — código que ativa a empresa e o primeiro admin (`DEC-RH-29`).

| Coluna | Tipo | Obrig. | Observação |
|---|---|---|---|
| id | uuid | Sim | PK |
| company_id | uuid | Sim | FK `company`; RLS |
| code_hash | varchar(64) | Sim | SHA-256 do código (mesmo esquema do refresh token); `UNIQUE` |
| created_by_platform_admin_id | uuid | Sim | FK `platform_admin` |
| created_at, expires_at | timestamptz | Sim | Validade 7 dias (`DEC-RH-37`) |
| used_at | timestamptz | Não | Preenchido ao ativar |
| used_by_person_id | uuid | Não | Quem ativou (vira `ADMIN`) |
| revoked_at, revoked_by_platform_admin_id | | Não | Cancelado pelo Painel |

Regras: no máximo **um código válido por empresa** (índice único parcial `WHERE used_at IS NULL AND revoked_at IS
NULL`); gerar outro revoga o anterior; empresa já ativada (tem `ADMIN`) não gera código de ativação — a partir
daí entra o convite de equipe.

**`company_invite`** — convite de equipe, um por pessoa convidada (`DEC-RH-30`).

| Coluna | Tipo | Obrig. | Observação |
|---|---|---|---|
| id | uuid | Sim | PK; `UNIQUE (id, company_id)` |
| company_id | uuid | Sim | FK `company`; RLS |
| code_hash | varchar(64) | Sim | `UNIQUE` |
| role | varchar(20) | Sim | Papel que a pessoa recebe (`MEMBER`/`MANAGER`/`HR`/`ADMIN`) |
| department_id, job_title | | Não | Lotação inicial (FK composta para `department`) |
| invitee_email | varchar(254) | Sim | E-mail de quem é convidado; o aceite só vale para a conta com esse e-mail, sem diferenciar maiúsculas (`DEC-RH-37`). Nenhum e-mail é enviado |
| invitee_label | varchar(150) | Não | "Para quem é" (ex.: "Maria – RH"), só para reconhecer na lista |
| created_by_membership_id | uuid | Não | FK composta `membership`; `ADMIN` e `HR` criam, só `ADMIN` convida `ADMIN` (`DEC-RH-38`) |
| created_by_platform_admin_id | uuid | Não | Quando a Arktall convida durante um acesso de suporte (`DEC-RH-40`). `CHECK`: exatamente um dos dois autores |
| created_at, expires_at | timestamptz | Sim | Validade 7 dias (`DEC-RH-37`) |
| used_at, used_by_membership_id | | Não | Vínculo criado ao aceitar |
| revoked_at, revoked_by_membership_id | | Não | Cancelado pela empresa |

Ao aceitar: cria `membership` `EMPLOYEE` com o papel do convite e `start_date` = data do aceite (RI-01 exige data
de contratação) — **ou**, se a pessoa já tem vínculo `CANDIDATE` aberto nessa empresa (RI-04: um vínculo aberto por
empresa), converte esse vínculo pelo `hireCandidate` existente em vez de criar outro.

Regra extra: no máximo um convite válido por (empresa, e-mail) — gerar outro para o mesmo e-mail revoga o anterior.

**`support_access_grant`** — permissão do cliente para a Arktall agir sobre a equipe (`DEC-RH-40`).

| Coluna | Tipo | Obrig. | Observação |
|---|---|---|---|
| id | uuid | Sim | PK; `UNIQUE (id, company_id)` |
| company_id | uuid | Sim | FK `company`; RLS |
| granted_by_membership_id | uuid | Sim | FK composta `membership`; só `ADMIN` concede |
| reason | varchar(500) | Não | Por que pediu suporte |
| granted_at, expires_at | timestamptz | Sim | Prazo escolhido pelo `ADMIN` (24 h, 7 dias ou 30 dias; padrão 7 dias) |
| revoked_at, revoked_by_membership_id | | Não | O `ADMIN` encerra quando quiser |

No máximo um acesso válido por empresa (índice único parcial). Toda ação da Arktall durante o acesso guarda
`platform_admin` e motivo na própria linha que ela cria ou muda (convite, `membership_assignment`, desligamento) —
o histórico já é só de acréscimo. Sem acesso válido, o Painel só vê a equipe em contagem.

**`company` ganha o cadastro inteiro** (`DEC-RH-29`, `DEC-RH-41`) — colunas novas na V3 (ainda antes do deploy
zero, `DEC-RH-22`):

| Grupo | Colunas | Obrig. |
|---|---|---|
| Identificação | `legal_name`, `trade_name` (já existem); `tax_id` passa a **14 caracteres sem máscara** (aceita letras nas 12 primeiras posições — CNPJ alfanumérico), com `tax_id_root` = 8 primeiros (coluna gerada, para filiais no futuro); `opening_date`, `legal_nature_code` (natureza jurídica), `size` (`MEI`/`ME`/`EPP`/`OTHER`) | Razão social, CNPJ, porte |
| Fiscal/trabalhista | `tax_regime` (`SIMPLES`/`PRESUMED`/`REAL`/`MEI`), `main_cnae`, `esocial_tax_classification` (classificação tributária), `fpas_code`, `state_registration`, `municipal_registration` | Regime e CNAE; o resto pode ficar vazio até a admissão (MVP-4) |
| Endereço | `postal_code`, `street`, `number`, `complement`, `district`, `city`, `state` (UF) | Todos menos complemento |
| Contatos | `phone`, `contact_email`, `website` | Telefone e e-mail |
| Responsável legal | `legal_rep_name`, `legal_rep_cpf`, `legal_rep_role` | Nome e CPF |
| Escritório contábil | `accounting_firm_name`, `accounting_firm_tax_id` (CNPJ ou CRC), `accounting_contact_name`, `accounting_phone`, `accounting_email` | Nenhum (nem toda empresa informa no começo) |
| Visual | `logo` (arquivo, onde guardar = mesma decisão da `DA-08`; no MVP-1, no banco com limite de tamanho), `brand_color` | Nenhum |

Validações no backend: dígitos verificadores do CNPJ (alfanumérico) e do CPF, CEP com 8 dígitos, UF válida,
CNAE no formato de 7 dígitos. Filiais ficam fora do MVP (uma empresa = um CNPJ). O escritório contábil fica como
dados no cadastro por enquanto; vira ator próprio no Portal do contador (`DEC-RH-42`).

### 5.2 Formato do código

**5 caracteres** (ex.: `7K3Q9`), com alfabeto sem caracteres confundíveis (`23456789ABCDEFGHJKLMNPQRSTUVWXYZ` —
sem `0/O`, `1/I/L`). Gerado com `SecureRandom`; mostrado **uma única vez** ao criar (o banco só guarda o hash).
Comparação ignora maiúsculas e espaços. São ~25 bits, por isso o código **nunca vale sozinho** (`DEC-RH-37`):

- **Ativação:** a pessoa digita a **raiz do CNPJ** (8 primeiros caracteres) + o código. O hash cobre os dois
  (`sha256(raiz + código)`), então chutar exige acertar a empresa e o código.
- **Convite:** a pessoa digita o código; só vale se o e-mail da conta logada for o `invitee_email` do convite.
  O hash é do código; o e-mail é conferido depois de achar o convite.
- Limite: 5 tentativas erradas por conta a cada 15 min, e um limite geral do endpoint. Erro sempre com a mesma
  mensagem ("código, CNPJ ou e-mail não conferem"), para não revelar qual parte errou.
- Colisão: ao gerar, se o hash já existir entre os válidos, sorteia de novo.

### 5.3 Endpoints novos

| Método e rota | Quem | Para quê |
|---|---|---|
| `GET /api/me` | logado | Quem sou: pessoa, se é `platform_admin`, empresas e papel em cada (alimenta menu e troca de empresa) |
| `GET /api/companies` | `platform_admin` | Lista de empresas no Painel (status, ativada ou não) |
| `PUT /api/companies/{id}` | `platform_admin` | Editar o cadastro completo |
| `POST /api/companies/{id}/activation-codes` | `platform_admin` | Gera código (devolve o código em claro uma vez) |
| `DELETE /api/companies/{id}/activation-codes/current` | `platform_admin` | Revoga |
| `POST /api/activations` | logado | Resgata o código: vira `ADMIN` da empresa |
| `GET/POST /api/companies/{id}/invites`, `DELETE …/{inviteId}` | `ADMIN`/`HR` | Convites de equipe |
| `POST /api/invites/accept` | logado | Resgata o convite: entra na equipe |
| `GET /api/companies/{id}/memberships` | `ADMIN`/`HR` | Lista de pessoas da empresa (hoje não existe listagem) |
| `POST/DELETE /api/companies/{id}/support-access` | `ADMIN` | Concede / encerra o acesso de suporte da Arktall |
| `GET /api/companies/{id}/onboarding` | `ADMIN`/`HR` | Progresso dos Primeiros passos — **derivado** (tem departamento? tem RH? …), sem tabela |

Observações: `POST /api/activations` e `POST /api/invites/accept` não têm `companyId` na URL — o serviço descobre a
empresa pelo código e aplica o RLS dela com o `CompanyRlsContext` (mesmo padrão do cadastro de empresa no Passo 1).
O primeiro `platform_admin` continua semeado à mão; para desenvolvimento e vídeos, um **seed de demonstração**
(perfil Spring `demo`) cria o admin da Arktall e uma empresa exemplo.

### 5.4 Sessão no app

O backend já devolve access token (15 min) + refresh token. **"Lembrar de mim" entra no MVP** (`DEC-RH-39`):
o login recebe `rememberMe`; a sessão guarda essa escolha e o refresh token vale **30 dias** se marcado, **12 h**
se não. Marcado: refresh token no armazenamento seguro da `Platform` (desktop: Tauri `stronghold`/`store`
criptografado; web: armazenamento persistente). Desmarcado: só em memória (fechar o app ou o navegador encerra a
sessão). Renovação automática quando o access token vence.

## 6. Mapa de telas do MVP-1

```
Entrada (sem login)
  ├─ Entrar
  ├─ Criar conta
  └─ "Tenho um código"  → pede login/cadastro antes → resgata ativação ou convite

Depois do login (GET /api/me decide para onde vai)
  ├─ É platform_admin? → item "Painel Arktall" no menu
  │     Painel: Empresas (lista, status) → Nova empresa (cadastro completo) → Gerar código
  ├─ Tem 1 empresa → vai direto para a Início dela
  ├─ Tem várias → escolhe; depois troca pelo topo da tela
  └─ Não tem empresa → área pessoal (perfil global; no MVP-3 entram vagas e candidaturas)

Dentro da empresa (menu muda pelo papel)
  ├─ Início: "o que precisa da sua atenção" + Primeiros passos enquanto não concluídos
  ├─ Pessoas: lista, convidar (gera código), promover, transferir, desligar     [ADMIN/HR]
  ├─ Departamentos: árvore, criar, renomear, mover                               [ADMIN/HR]
  └─ Empresa: dados cadastrais (leitura para o cliente; edição pelo Painel)      [ADMIN]
```

Primeiros passos do `ADMIN`: (1) confira os dados da empresa → (2) convide seu RH → (3) monte os departamentos
(sugestões prontas) → (4) convide a equipe. Do `HR` que entra: (1) departamentos → (2) equipe. Cada passo
pode ser pulado e retomado; o progresso é derivado do que já existe.

Princípios de tela adotados (`DEC-RH-35`): tarefas, não tabelas; início com o que precisa de atenção; tela
vazia ensina; cada um vê só o que pode fazer; processo longo em passos; troca de empresa só para quem tem mais de
uma. Vocabulário: nunca "vínculo"/"membership" na tela — "pessoa", "funcionário", "equipe".

## 7. Testes

- Backend: o que já existe (unitário + Postgres real via Testcontainers) + testes de integração das tabelas novas
  (código usado uma vez, expirado, revogado, um válido por empresa, RLS) e do CORS das três origens.
- Telas: Vitest (componentes) + **Playwright em Chromium e WebKit** contra o backend local, cobrindo a história do
  MVP-1 inteira (Painel → código → ativação → convite → departamentos).
- CI (GitHub Actions): backend + Playwright no Ubuntu; build Tauri no Ubuntu e no Windows; artefatos dos
  instaladores anexados a cada versão.

## 8. Ordem de implementação (cada passo = um commit)

| Passo | Conteúdo |
|---|---|
| 1 | Backend: `GET /api/me`, listagem de empresas e de pessoas, CORS (3 origens), seed `demo` |
| 2 | Backend: cadastro completo da empresa (V3) + `company_activation_code` + resgate |
| 3 | Backend: `company_invite` + aceite (inclui conversão de candidato) + progresso dos Primeiros passos |
| 3b | Backend: `support_access_grant` + ações da Arktall na equipe durante o acesso; "lembrar de mim" na sessão |
| 4 | Monorepo `apps/` + `ui` com tema, componentes base, porta `Platform` (web), login/cadastro, `GET /api/me` |
| 5 | `desktop` (Tauri 2) com a implementação Tauri da `Platform`; roda no Fedora |
| 6 | Telas: Painel Arktall, código, ativação, Primeiros passos, Pessoas, Departamentos |
| 7 | Playwright (Chromium + WebKit) com a história do MVP-1; CI com build Windows; roteiro de teste manual no Windows |

Pré-requisitos de ambiente para o passo 5: Rust (`rustup`, sem sudo) e, no Fedora,
`sudo dnf install webkit2gtk4.1-devel libappindicator-gtk3-devel librsvg2-devel` (o fundador roda).

## 9. Rodada de decisão do MVP-1 — respondida em 2026-11-22

1. Campos do cadastro da empresa → `DEC-RH-41` (seção 5.1). Filiais fora do MVP, CNPJ preparado.
2. Códigos de 5 caracteres, 7 dias, amarrados à raiz do CNPJ ou ao e-mail → `DEC-RH-37` (seção 5.2).
3. `ADMIN` e `HR` convidam; só `ADMIN` convida `ADMIN` → `DEC-RH-38`.
4. "Lembrar de mim" no MVP → `DEC-RH-39` (seção 5.4).
5. Cadastro só pela Arktall; ação da Arktall na equipe só com acesso de suporte concedido → `DEC-RH-40`.
